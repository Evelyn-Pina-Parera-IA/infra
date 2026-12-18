 import { Plugin } from "@opencode/plugin";

export default Plugin.define({
        id: "telegram-notifications",

        setup(ctx) {
            const token = "9278584443:AAG_90Ld3-ygp9PXv9QNstuZf7mb3YE1PWc*";
            const chatId = "8570445683";

            console.log("[Telegram] Plugin V2 cargado");

            if (!token || !chatId) {
                console.error("[Telegram] Faltan credenciales");
                return;
            }

            const controller = new AbortController();

            async function notify(message) {
                try {
                    const response = await fetch(
                        `https://api.telegram.org/bot${token}/sendMessage`,
                        {
                            method: "POST",
                            headers: {
                                "Content-Type": "application/json",
                            },
                            body: JSON.stringify({
                                chat_id: chatId,
                                text: message,
                            }),
                            signal: AbortSignal.timeout(5000),
                        }
                    );

                    if (!response.ok) {
                        console.error(
                            "[Telegram] HTTP:",
                            response.status,
                            await response.text()
                        );
                    }
                } catch (error) {
                    console.error("[Telegram]", error);
                }
            }

            void (async () => {
                try {
                    const events = ctx.event.subscribe({
                        types: [
                            "session.execution.succeeded",
                            "session.execution.failed",
                            "permission.asked",
                            "form.created",
                        ],
                        signal: controller.signal,
                    });

                    for await (const event of events) {
                        const directory =
                            event.location?.directory ??
                            ctx.location.directory ??
                            "";

                        const project =
                            directory.split("/").filter(Boolean).pop() ??
                            "OpenCode";

                        const session =
                            event.data?.sessionID ??
                            event.data?.session?.id ??
                            "Desconocida";

                        const footer =
                            `\n📁 Proyecto: ${project}` +
                            `\n🆔 Sesión: ${session}`;

                        switch (event.type) {
                            case "session.execution.succeeded":
                                await notify(
                                    "✅ OpenCode ha terminado" + footer
                                );
                                break;

                            case "session.execution.failed":
                                await notify(
                                    "❌ OpenCode ha fallado" + footer
                                );
                                break;

                            case "permission.asked":
                                await notify(
                                    "🔐 OpenCode necesita autorización" +
                                    footer
                                );
                                break;

                            case "form.created":
                                await notify(
                                    "❓ OpenCode necesita una respuesta" +
                                    footer
                                );
                                break;
                        }
                    }
                } catch (error) {
                    if (!controller.signal.aborted) {
                        console.error("[Telegram] Eventos:", error);
                    }
                }
            })();

            return () => controller.abort();
        },
    });

