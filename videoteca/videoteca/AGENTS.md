# Shared Agent Memory

All agents must:

1. Consult .memory before making changes.
2. Respect documented architecture decisions.
3. Respect documented databases decisions.
4. Record important technical decisions.
5. Record current-state.md after complete a task.
6. Do not store credentials or secrets.
7. Never overwrite another agent's memory without checking for conflicting changes.
8. All fixed errors must be documented and indexed in .memory/learnings.md document.

## Metodologia obligatòria

Abans d'iniciar qualsevol tasca de desenvolupament, consulta
`METODOLOGIA.md` i segueix estrictament tots els procediments
i requisits que s'hi defineixen.

Aquesta metodologia és d'obligat compliment per a tots els agents,
sense excepcions..