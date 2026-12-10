import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const GEMINI_MODEL = "gemini-2.5-flash";
const GEMINI_URL =
  `https://generativelanguage.googleapis.com/v1beta/models/${GEMINI_MODEL}:generateContent`;

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers":
    "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      ...corsHeaders,
      "Content-Type": "application/json",
    },
  });
}

interface WizardDataPayload {
  appType?: unknown;
  appName?: unknown;
  appGoal?: unknown;
  targetAudience?: unknown;
  screens?: unknown;
  entryScreen?: unknown;
  dataStorage?: unknown;
  authMethod?: unknown;
  offlineFirst?: unknown;
  capabilities?: unknown;
  aiRole?: unknown;
  designStyle?: unknown;
  language?: unknown;
  extraRules?: unknown;
  primaryColor?: unknown;
  secondaryColor?: unknown;
  fontFamily?: unknown;
  uiComponents?: unknown;
  features?: unknown;
  extraNotes?: unknown;
}

interface RequestPayload {
  action?: unknown;
  wizardData?: WizardDataPayload;
  previousPrompt?: unknown;
  adjustmentText?: unknown;
  appType?: unknown;
  features?: unknown;
  designStyle?: unknown;
  extraNotes?: unknown;
}

interface GeminiResponsePayload {
  masterPrompt: string;
  versionsUsed: {
    agp: string;
    gradle: string;
    kotlin: string;
    ksp: string;
    composeBom: string;
  };
  warnings?: string[];
}

function asString(value: unknown, fallback = ""): string {
  return typeof value === "string" && value.trim().length > 0
    ? value.trim()
    : fallback;
}

function asStringList(value: unknown): string[] {
  if (!Array.isArray(value)) return [];
  return value
    .filter((item): item is string => typeof item === "string" && item.trim().length > 0)
    .map((item) => item.trim());
}

Deno.serve(async (req: Request): Promise<Response> => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { status: 200, headers: corsHeaders });
  }
  if (req.method !== "POST") {
    return json({ error: "Método não permitido. Usa POST." }, 405);
  }

  try {
    const supabaseUrl = Deno.env.get("SUPABASE_URL");
    const supabaseAnonKey = Deno.env.get("SUPABASE_ANON_KEY");
    const geminiApiKey = Deno.env.get("GEMINI_API_KEY");

    if (!supabaseUrl || !supabaseAnonKey || !geminiApiKey) {
      return json(
        { error: "Falta configurar GEMINI_API_KEY ou variáveis do Supabase nos Secrets das Edge Functions." },
        500,
      );
    }

    const authHeader = req.headers.get("Authorization");
    if (!authHeader) {
      return json({ error: "Unauthorized" }, 401);
    }

    const supabase = createClient(supabaseUrl, supabaseAnonKey, {
      global: {
        headers: { Authorization: authHeader },
      },
    });

    const {
      data: { user },
      error: authError,
    } = await supabase.auth.getUser();

    if (authError || !user) {
      return json({ error: "Unauthorized" }, 401);
    }

    // Garante que existe perfil para o utilizador antes de gravar prompts
    await supabase.from("profiles").upsert(
      {
        id: user.id,
        email: user.email ?? "",
      },
      { onConflict: "id", ignoreDuplicates: true },
    );

    // Verifica rate limit (se a função existir)
    const { data: withinLimit, error: rateLimitError } = await supabase.rpc(
      "check_rate_limit",
    );

    if (!rateLimitError && withinLimit === false) {
      return json(
        { error: "Limite de 5 gerações/hora atingido. Tenta mais tarde." },
        429,
      );
    }

    // Lê template base de admin_settings sem falhar se a linha não existir
    const { data: settings } = await supabase
      .from("admin_settings")
      .select("version_template, template_version")
      .eq("id", true)
      .maybeSingle();

    const versionTemplate = settings?.version_template ?? "";
    const templateVersion = settings?.template_version ?? 1;

    let payload: RequestPayload;
    try {
      payload = await req.json();
    } catch {
      return json({ error: "Body JSON inválido." }, 400);
    }

    const action = asString(payload.action, "generate");

    let systemInstruction = "";
    let userPromptText = "";
    let title = "Prompt Mestre";
    let appType = "App Android";
    let designStyle = "Material 3";
    let features: string[] = [];
    let extraNotes = "";

    if (action === "adjust") {
      const previousPrompt = asString(payload.previousPrompt);
      const adjustmentText = asString(payload.adjustmentText);

      if (!previousPrompt || !adjustmentText) {
        return json(
          { error: "Parâmetros 'previousPrompt' e 'adjustmentText' são obrigatórios para ajustar." },
          400,
        );
      }

      systemInstruction = `
És um arquiteto Android sénior especializado em Kotlin, Jetpack Compose e Material 3.
Vais receber um PROMPT MESTRE existente e um pedido de ajuste do utilizador.
Aplica o ajuste pedido mantendo toda a estrutura técnica, regras de build (Gradle 8.7, AGP 8.5.0, Kotlin 2.0.0, KSP 2.0.0-1.0.21, Compose BOM 2024.09.00, compileSdk 34, targetSdk 34, minSdk 26, JVM 17), qualidade e clareza do prompt original.
Devolve APENAS JSON válido seguindo o schema definido.
`.trim();

      userPromptText = `
PROMPT ATUAL:
${previousPrompt}

AJUSTE PEDIDO PELO UTILIZADOR:
${adjustmentText}
`.trim();
    } else {
      const wd = payload.wizardData ?? {};
      appType = asString(wd.appType ?? payload.appType);
      if (!appType) {
        return json(
          { error: "Parâmetro 'appType' inválido ou em falta." },
          400,
        );
      }

      const appName = asString(wd.appName, `Projeto ${appType}`);
      const appGoal = asString(wd.appGoal);
      const targetAudience = asString(wd.targetAudience, "Clientes Finais");
      const screens = asStringList(wd.screens);
      const entryScreen = asString(wd.entryScreen, "Ecrã Principal");
      const dataStorage = asString(wd.dataStorage, "Nuvem (Supabase / PostgreSQL)");
      const authMethod = asString(wd.authMethod, "Sem Autenticação");
      const offlineFirst = Boolean(wd.offlineFirst);
      const capabilities = asStringList(wd.capabilities);
      const aiRole = asString(wd.aiRole);
      designStyle = asString(wd.designStyle ?? payload.designStyle, "Material 3 Expressivo");
      const language = asString(wd.language, "Português (PT-PT)");
      const primaryColor = asString(wd.primaryColor, "Azul Padrão (#1976D2)");
      const secondaryColor = asString(wd.secondaryColor, "Verde Padrão (#388E3C)");
      const fontFamily = asString(wd.fontFamily, "Roboto (Padrão Android)");
      const uiComponents = asStringList(wd.uiComponents);
      const extraRules = asString(wd.extraRules ?? wd.extraNotes ?? payload.extraNotes);

      features = asStringList(wd.features ?? payload.features);
      if (features.length === 0) {
        features = [...screens, ...capabilities];
      }
      if (features.length === 0) {
        features = ["Estrutura Base"];
      }
      extraNotes = extraRules;

      const today = new Date().toISOString().slice(0, 10);
      title = `${appName} — ${today}`;

      systemInstruction = `
És um arquiteto Android sénior especializado em Kotlin, Jetpack Compose, Material 3 e engenharia de software de produção.
O teu objetivo é gerar um PROMPT MESTRE completo, claro, detalhado e pronto a colar diretamente no Google AI Studio para construir uma aplicação Android de alta qualidade.

REGRAS OBRIGATÓRIAS:
1. Usa rigorosamente as versões compatíveis: Gradle 8.7, AGP 8.5.0, Kotlin 2.0.0, KSP 2.0.0-1.0.21, Compose BOM 2024.09.00, compileSdk 34, targetSdk 34, minSdk 26, JVM 17 (sintaxe compilerOptions do Kotlin 2.0 fora do bloco android).
2. Segue o Template Base abaixo se existir.
3. Escreve o prompt mestre em ${language}, estruturado por secções claras: Visão Geral, Configuração de Build, Arquitetura & Persistência, Fluxos & Ecrãs, Capacidades & Segurança, Design System & UI, e Critérios de Qualidade.
4. Devolve SEMPRE JSON válido em conformidade estrita com o schema definido.

TEMPLATE BASE (v${templateVersion}):
${versionTemplate}

ESPECIFICAÇÃO DO PROJETO:
- Nome da App: ${appName}
- Tipo de Aplicação: ${appType}
- Objetivo: ${appGoal || "Não especificado"}
- Público-alvo: ${targetAudience}
- Ecrãs / Módulos: ${screens.join(", ") || features.join(", ")}
- Ecrã Inicial: ${entryScreen}
- Armazenamento de Dados: ${dataStorage}
- Autenticação: ${authMethod}
- Suporte Offline-First (Room): ${offlineFirst ? "Sim" : "Não"}
- Capacidades / Integrações: ${capabilities.join(", ") || "Nenhuma"}
- Papel da IA: ${aiRole || "Não aplicável"}
- Estilo Visual: ${designStyle}
- Cor Primária: ${primaryColor}
- Cor Secundária: ${secondaryColor}
- Tipografia / Fonte: ${fontFamily}
- Componentes de UI: ${uiComponents.join(", ") || "Cards (Material 3), Bottom Navigation"}
- Idioma da App: ${language}
- Regras Extra: ${extraRules || "Nenhuma"}
`.trim();

      userPromptText = "Gera o prompt mestre completo agora.";
    }

    const geminiRequestBody = {
      systemInstruction: {
        parts: [{ text: systemInstruction }],
      },
      contents: [
        {
          role: "user",
          parts: [{ text: userPromptText }],
        },
      ],
      generationConfig: {
        temperature: 0.4,
        maxOutputTokens: 8192,
        responseMimeType: "application/json",
        responseSchema: {
          type: "OBJECT",
          properties: {
            masterPrompt: { type: "STRING" },
            versionsUsed: {
              type: "OBJECT",
              properties: {
                agp: { type: "STRING" },
                gradle: { type: "STRING" },
                kotlin: { type: "STRING" },
                ksp: { type: "STRING" },
                composeBom: { type: "STRING" },
              },
              required: ["agp", "gradle", "kotlin", "ksp", "composeBom"],
            },
            warnings: {
              type: "ARRAY",
              items: { type: "STRING" },
            },
          },
          required: ["masterPrompt", "versionsUsed"],
        },
      },
    };

    const geminiResponse = await fetch(`${GEMINI_URL}?key=${geminiApiKey}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      signal: AbortSignal.timeout(55_000),
      body: JSON.stringify(geminiRequestBody),
    });

    if (!geminiResponse.ok) {
      const detail = await geminiResponse.text();
      return json(
        { error: `Erro Gemini (${geminiResponse.status})`, detail: detail.slice(0, 300) },
        502,
      );
    }

    const geminiData = await geminiResponse.json();
    const parts = geminiData?.candidates?.[0]?.content?.parts ?? [];
    const rawText = parts
      .map((p: { text?: string }) => p.text ?? "")
      .join("")
      .trim();

    let parsed: GeminiResponsePayload;
    try {
      parsed = JSON.parse(rawText) as GeminiResponsePayload;
    } catch {
      return json({ error: "Resposta da IA não é JSON válido." }, 502);
    }

    if (!parsed || typeof parsed.masterPrompt !== "string" || !parsed.versionsUsed) {
      return json({ error: "Resposta da IA sem masterPrompt válido." }, 502);
    }

    if (action !== "adjust") {
      await supabase.from("prompts").insert({
        user_id: user.id,
        title,
        app_type: appType,
        answers_json: {
          features,
          designStyle,
          extraNotes,
          versionsUsed: parsed.versionsUsed,
        },
        generated_prompt: parsed.masterPrompt,
        template_version: templateVersion,
      });

      await supabase.from("generation_log").insert({ user_id: user.id });
    }

    return json({
      prompt: parsed.masterPrompt,
      versionsUsed: parsed.versionsUsed,
      warnings: parsed.warnings ?? [],
    });
  } catch (err) {
    const message = err instanceof Error ? err.message : String(err);
    return json({ error: message }, 500);
  }
});
