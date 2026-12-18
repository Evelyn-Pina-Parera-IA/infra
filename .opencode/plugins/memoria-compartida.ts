import { Plugin } from "@opencode/plugin"
import { Effect } from "effect"
import { promises as fs } from "node:fs"
import { join } from "node:path"
import { randomUUID } from "node:crypto"

/**
 * Plugin: memoria-compartida
 *
 * Permite compartir la memoria persistente entre diferentes sesiones de IA y agentes
 * del mismo proyecto. La memoria se almacena exclusivamente en ficheros .md de la
 * carpeta .memory/ (sin bases de datos ni servicios adicionales).
 *
 * Integra con el servidor MCP de memoria instalado (opencode-md-memory) usando el
 * mismo formato de fichero shared-memory-v1, por lo que tanto el plugin como el MCP
 * leen/escriben los mismos recuerdos.
 *
 * Características:
 * 1. Recuperación automática de memoria (hook ctx.session.hook "context")
 * 2. Aprendizaje automático (evento session.execution.succeeded)
 * 3. Memoria compartida entre todos los agentes y subagentes del proyecto
 * 4. Estructura por categorías: architecture, decision, solution, failure, convention, task_state
 * 5. Cada recuerdo: id, titulo, categoria, contenido, fecha, hora, validacion
 */

const CATEGORIES = ["architecture", "decision", "solution", "failure", "convention", "task_state"] as const
type Category = (typeof CATEGORIES)[number]

const PLUGIN_ID = "memoria-compartida"
const SOURCE_AGENT = "plugin:memoria-compartida"

// Caché por sesión de recuerdos ya recuperados (evita inyecciones duplicadas)
const recoveredCache = new Map<string, Array<{ id: string; title: string; category: string; content: string; created_at: string }>>()

// Helper para ejecutar un Effect y obtener el valor.
// Effect v4 es thenable: await devuelve { _tag: "Success", value: A }
// runPromise lo desempaqueta directamente.
const runEffect = async <A>(effectOrPromise: any): Promise<A> => {
  const result = await effectOrPromise
  if (result && typeof result === "object" && "_tag" in result && result._tag === "Success") {
    return result.value as A
  }
  return result as A
}

// ---------------------------------------------------------------------------
// Tipos de memoria (formato shared-memory-v1, compatible con el servidor MCP)
// ---------------------------------------------------------------------------

interface MemoryMeta {
  id: string
  project: string
  category: Category
  title: string
  source_agent: string
  version: number
  created_at: string
  updated_at: string
  validation: string
}

interface MemoryItem extends MemoryMeta {
  content: string
}

function formatMemory(meta: MemoryMeta, content: string): string {
  return `<!-- shared-memory-v1\n${JSON.stringify(meta)}\n-->\n\n# ${meta.title}\n\n${content.trim()}\n`
}

function parseMemory(raw: string): MemoryItem | null {
  const match = raw.match(/^<!-- shared-memory-v1\n([^\n]+)\n-->\n\n# ([^\r\n]+)\n\n([\s\S]*)$/)
  if (!match) return null
  try {
    const meta = JSON.parse(match[1]) as MemoryMeta
    if (match[2] !== meta.title) return null
    return { ...meta, content: match[3].trim() }
  } catch {
    return null
  }
}

async function readMemoryFile(filePath: string): Promise<MemoryItem | null> {
  try {
    const raw = await fs.readFile(filePath, "utf8")
    return parseMemory(raw)
  } catch {
    return null
  }
}

async function listProjectMemories(project: string, category?: Category): Promise<MemoryItem[]> {
  const cats = category ? [category] : CATEGORIES
  const results: MemoryItem[] = []
  for (const cat of cats) {
    const dir = join(".memory", project, cat)
    let names: string[]
    try {
      names = await fs.readdir(dir)
    } catch {
      continue
    }
    for (const name of names) {
      if (!name.endsWith(".md")) continue
      const item = await readMemoryFile(join(dir, name))
      if (item && item.project === project && item.category === cat) {
        results.push(item)
      }
    }
  }
  return results.sort((a, b) => b.updated_at.localeCompare(a.updated_at))
}

async function searchProjectMemories(project: string, query: string, limit = 5): Promise<MemoryItem[]> {
  const all = await listProjectMemories(project)
  const q = query.toLowerCase().trim()
  if (!q) return all.slice(0, limit)
  const words = q.split(/\s+/).filter(Boolean)
  const scored = all.map(item => {
    const haystack = `${item.title} ${item.content}`.toLowerCase()
    const matched = words.filter(w => haystack.includes(w)).length
    const titleBoost = item.title.toLowerCase().includes(q) ? 10 : 0
    const contentBoost = haystack.includes(q) ? 5 : 0
    return { item, score: titleBoost + contentBoost + matched }
  }).filter(x => x.score > 0)
  return scored
    .sort((a, b) => b.score - a.score || b.item.updated_at.localeCompare(a.item.updated_at))
    .slice(0, limit)
    .map(x => x.item)
}

async function createMemory(
  project: string,
  category: Category,
  title: string,
  content: string,
  validation = "pendiente"
): Promise<void> {
  const id = randomUUID()
  const now = new Date().toISOString()
  const meta: MemoryMeta = {
    id,
    project,
    category,
    title: title.slice(0, 120),
    source_agent: SOURCE_AGENT,
    version: 1,
    created_at: now,
    updated_at: now,
    validation,
  }
  const dir = join(".memory", project, category)
  await fs.mkdir(dir, { recursive: true })
  await fs.writeFile(join(dir, `${id}.md`), formatMemory(meta, content), "utf8")
}

function extractKeywords(text: string): string[] {
  return text
    .toLowerCase()
    .replace(/[^\w\sáéíóúñü]/g, " ")
    .split(/\s+/)
    .filter((w) => w.length > 4)
    .slice(0, 8)
}

// ---------------------------------------------------------------------------
// Plugin
// ---------------------------------------------------------------------------

export default Plugin.define({
  id: PLUGIN_ID,

  async setup(ctx) {
    const projectDir = ctx.location.directory
    const project = projectDir.split("/").filter(Boolean).pop() || "proyecto"

    console.log(`[${PLUGIN_ID}] Plugin iniciado. Proyecto: ${project}`)

    // Verificar integración con el servidor MCP de memoria
    try {
      const mcpServers = await runEffect(ctx.mcp.list())
      // eslint-disable-next-line @typescript-eslint/no-explicit-any
      const hasVideotecaMCP = (mcpServers as any[]).some(([name]) => name === "videoteca")
      if (hasVideotecaMCP) {
        console.log(`[${PLUGIN_ID}] Integración con MCP 'videoteca' verificada (formato shared-memory-v1).`)
      } else {
        console.log(`[${PLUGIN_ID}] Nota: MCP 'videoteca' no encontrado; usando acceso directo a ficheros .md.`)
      }
    } catch (err) {
      console.log(`[${PLUGIN_ID}] No se pudo verificar el MCP; usando acceso directo a ficheros .md.`)
    }

    // =======================================================================
    // 1. RECUPERACIÓN AUTOMÁTICA DE MEMORIA
    //    Hook: ctx.session.hook("context") — antes de que el agente resuelva la tarea
    // =======================================================================
    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    ;(ctx.session as any).hook("context", (input: any) =>
      Effect.promise(async () => {
          try {
            // Evitar inyecciones duplicadas para la misma sesión
            if (recoveredCache.has(input.sessionID)) return

            const sessionInfo = await runEffect(ctx.session.get({ sessionID: input.sessionID }))
            // eslint-disable-next-line @typescript-eslint/no-explicit-any
            const sessionProject = (sessionInfo as any).projectID || project

            // Obtener el último mensaje del usuario para identificar la tarea actual
            const userMsg = input.messages.filter((m: any) => m.role === "user").pop()
            if (!userMsg) return

            const taskText =
              typeof userMsg.content === "string"
                ? userMsg.content
                : Array.isArray(userMsg.content)
                  ? userMsg.content
                      .filter((c: any) => c.type === "text")
                      .map((c: any) => c.text)
                      .join(" ")
                  : ""

            if (!taskText.trim()) return

            // Buscar recuerdos relevantes por palabras clave de la tarea
            const keywords = extractKeywords(taskText)
            if (keywords.length === 0) return

            const relevant = await searchProjectMemories(sessionProject, keywords.join(" "), 5)
            if (relevant.length === 0) return

            // Guardar en caché para no repetir la inyección
            recoveredCache.set(
              input.sessionID,
              relevant.map((m) => ({ id: m.id, title: m.title, category: m.category, content: m.content, created_at: m.created_at }))
            )

            // Construir bloque de contexto para el system prompt
            const contextBlocks = relevant
              .map((mem, i) => {
                const d = new Date(mem.created_at)
                return `### Recuerdo ${i + 1}: ${mem.title}
- Categoría: ${mem.category}
- Fecha: ${d.toLocaleDateString("es-ES")} ${d.toLocaleTimeString("es-ES", { hour: "2-digit", minute: "2-digit" })}
- Validación: ${mem.validation}
- Contenido: ${mem.content.slice(0, 700)}`
              })
              .join("\n\n")

            const systemText = `[MEMORIA COMPARTIDA - CONTEXTO RECUPERADO AUTOMÁTICAMENTE]
Se han recuperado ${relevant.length} recuerdo(s) de la memoria persistente del proyecto "${sessionProject}" que pueden ser relevantes para esta tarea:

${contextBlocks}

Usa esta información como referencia contextual. Prioriza recuerdos con validación "verificado". No repitas literalmente a menos que sea necesario.
---
`

            input.system.push({ type: "text", text: systemText } as any)
          } catch (err) {
            console.error(`[${PLUGIN_ID}] Error en recuperación de memoria:`, err)
          }
        })
    )

    // =======================================================================
    // 2. APRENDIZAJE AUTOMÁTICO
    //    Evento: session.execution.succeeded — cuando una tarea finaliza correctamente
    // =======================================================================
    const controller = new AbortController()

    void (async () => {
      try {
        // ctx.event.subscribe() devuelve un Stream de eventos; filtra por tipo en el bucle
        const stream = ctx.event.subscribe()

        for await (const event of stream) {
          // eslint-disable-next-line @typescript-eslint/no-explicit-any
          const typedEvent = event as any
          if (typedEvent.type !== "session.execution.succeeded") continue

          try {
            const { sessionID } = typedEvent.data || {}
            if (!sessionID) continue

            const sessionInfo = await runEffect(ctx.session.get({ sessionID }))
            // eslint-disable-next-line @typescript-eslint/no-explicit-any
            const sessionProject = (sessionInfo as any).projectID || project

            // Obtener el historial de la sesión para analizar el trabajo realizado
            const messages = await runEffect<any[]>(ctx.session.context({ sessionID }))

            const assistantTexts = messages
              .filter((m: any) => m.role === "assistant")
              .map((m: any) =>
                typeof m.content === "string"
                  ? m.content
                  : Array.isArray(m.content)
                    ? m.content.filter((c: any) => c.type === "text").map((c: any) => c.text).join(" ")
                    : ""
              )
              .join("\n\n")

            if (!assistantTexts.trim()) continue

            // Analizar el trabajo realizado con el modelo para extraer aprendizajes
            const analysisResult = await runEffect<{ text: string }>(
              ctx.generate.text({
                prompt: `Eres un analista de memoria de software. Analiza el siguiente trabajo completado y extrae aprendizajes reutilizables para el proyecto "${sessionProject}".

TRABAJO REALIZADO (mensajes del asistente en la sesión):
${assistantTexts.slice(0, 6000)}

Identifica y clasifica en estas categorías:
1. DECISIONES TÉCNICAS (decision): elecciones de arquitectura, diseño, stack, patrones de diseño
2. ERRORES SOLUCIONADOS (failure): problemas técnicos encontrados y cómo se resolvieron
3. CONOCIMIENTOS REUTILIZABLES (solution): código, configuraciones, APIs, comandos, soluciones
4. CONVENCIONES (convention): estándares de código, nombres, estructura de archivos, reglas

Responde ÚNICAMENTE en formato JSON válido:
{
  "decisiones": [{"titulo": "...", "descripcion": "...", "importancia": "alta|media|baja"}],
  "errores": [{"titulo": "...", "descripcion": "...", "importancia": "alta|media|baja"}],
  "conocimientos": [{"titulo": "...", "descripcion": "...", "importancia": "alta|media|baja"}],
  "convenciones": [{"titulo": "...", "descripcion": "...", "importancia": "alta|media|baja"}]
}

Reglas:
- Descarta información trivial o duplicada
- Solo incluye aprendizajes verdaderamente reutilizables en futuras sesiones
- Los títulos deben ser concisos (máx. 120 caracteres)
- Las descripciones deben incluir contexto suficiente para reusarlas sin leer la sesión original`
              })
            )

            let parsed: any
            try {
              parsed = JSON.parse(analysisResult.text)
            } catch {
              const jsonMatch = analysisResult.text.match(/\{[\s\S]*\}/)
              if (!jsonMatch) continue
              parsed = JSON.parse(jsonMatch[0])
            }

            const now = new Date().toISOString()

            const mappings: Array<{ key: keyof typeof parsed; category: Category }> = [
              { key: "decisiones", category: "decision" },
              { key: "errores", category: "failure" },
              { key: "conocimientos", category: "solution" },
              { key: "convenciones", category: "convention" },
            ]

            for (const { key, category } of mappings) {
              const items = parsed[key] || []
              for (const item of items) {
                if (!item.titulo || !item.descripcion) continue

                // Evitar duplicados: buscar si ya existe un recuerdo con el mismo título
                const existing = await searchProjectMemories(sessionProject, item.titulo, 1)
                if (existing.length > 0 && existing[0].title.toLowerCase() === item.titulo.toLowerCase()) {
                  continue
                }

                await createMemory(
                  sessionProject,
                  category,
                  item.titulo,
                  `## Origen
Sesión: ${sessionID}
Fecha: ${now}
Agente: ${SOURCE_AGENT}

## Contenido
${item.descripcion}

## Importancia
${item.importancia ?? "media"}

## Validación
Pendiente de revisión por el equipo.`,
                  "pendiente"
                )
              }
            }

            console.log(`[${PLUGIN_ID}] Aprendizaje automático guardado para sesión ${sessionID} (proyecto: ${sessionProject})`)
          } catch (err) {
            console.error(`[${PLUGIN_ID}] Error procesando sesión.exitosa:`, err)
          }
        }
      } catch (err) {
        if (!controller.signal.aborted) {
          console.error(`[${PLUGIN_ID}] Error en suscripción de eventos:`, err)
        }
      }
    })()

  },
})
