package com.example.domain.model

enum class WireProtocol {
    OPENAI_COMPATIBLE,
    GEMINI_NATIVE,
    ANTHROPIC_NATIVE
}

enum class AiProviderType(
    val id: String,
    val displayName: String,
    val monogram: String,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val curatedModels: List<String>,
    val keyHint: String,
    val wireProtocol: WireProtocol,
    val taglineAr: String,
    val taglineEn: String
) {
    OPENAI(
        id = "openai",
        displayName = "OpenAI",
        monogram = "OA",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o-mini",
        curatedModels = listOf("gpt-4o-mini", "gpt-4o", "gpt-4.1-mini", "gpt-4.1", "o4-mini"),
        keyHint = "sk-proj-...",
        wireProtocol = WireProtocol.OPENAI_COMPATIBLE,
        taglineAr = "نماذج GPT-4o و o4 الدقيقة",
        taglineEn = "GPT-4o & o4 reasoning models"
    ),
    GEMINI(
        id = "gemini",
        displayName = "Google Gemini",
        monogram = "GM",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModel = "gemini-2.5-flash",
        curatedModels = listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash"),
        keyHint = "AIzaSy...",
        wireProtocol = WireProtocol.GEMINI_NATIVE,
        taglineAr = "سرعة فائقة وسياق طويل",
        taglineEn = "Fast multimodal & long context"
    ),
    ANTHROPIC(
        id = "anthropic",
        displayName = "Claude",
        monogram = "CL",
        defaultBaseUrl = "https://api.anthropic.com/v1",
        defaultModel = "claude-sonnet-4-20250514",
        curatedModels = listOf(
            "claude-sonnet-4-20250514",
            "claude-3-7-sonnet-20250219",
            "claude-3-5-haiku-20241022"
        ),
        keyHint = "sk-ant-api03-...",
        wireProtocol = WireProtocol.ANTHROPIC_NATIVE,
        taglineAr = "كتابة طبيعية وتحليل عميق",
        taglineEn = "Nuanced writing & deep analysis"
    ),
    GROQ(
        id = "groq",
        displayName = "Groq",
        monogram = "GQ",
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        defaultModel = "llama-3.3-70b-versatile",
        curatedModels = listOf(
            "llama-3.3-70b-versatile",
            "llama-3.1-8b-instant",
            "deepseek-r1-distill-llama-70b",
            "qwen-qwq-32b"
        ),
        keyHint = "gsk_...",
        wireProtocol = WireProtocol.OPENAI_COMPATIBLE,
        taglineAr = "استجابة لحظية فائقة السرعة",
        taglineEn = "Ultra-low latency LPU inference"
    ),
    DEEPSEEK(
        id = "deepseek",
        displayName = "DeepSeek",
        monogram = "DS",
        defaultBaseUrl = "https://api.deepseek.com",
        defaultModel = "deepseek-chat",
        curatedModels = listOf("deepseek-chat", "deepseek-reasoner"),
        keyHint = "sk-...",
        wireProtocol = WireProtocol.OPENAI_COMPATIBLE,
        taglineAr = "استدلال عميق وبرمجة متقنة",
        taglineEn = "Deep reasoning & coding precision"
    ),
    OPENROUTER(
        id = "openrouter",
        displayName = "OpenRouter",
        monogram = "OR",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultModel = "openai/gpt-4o-mini",
        curatedModels = listOf(
            "openai/gpt-4o-mini",
            "anthropic/claude-3.5-sonnet",
            "google/gemini-2.5-flash",
            "meta-llama/llama-3.3-70b-instruct",
            "deepseek/deepseek-r1"
        ),
        keyHint = "sk-or-v1-...",
        wireProtocol = WireProtocol.OPENAI_COMPATIBLE,
        taglineAr = "بوابة واحدة لمئات النماذج",
        taglineEn = "One key for hundreds of models"
    ),
    CUSTOM(
        id = "custom",
        displayName = "Custom API",
        monogram = "API",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o-mini",
        curatedModels = listOf("gpt-4o-mini", "mistral-large-latest", "grok-2-latest", "llama3.2"),
        keyHint = "Bearer token / API key",
        wireProtocol = WireProtocol.OPENAI_COMPATIBLE,
        taglineAr = "أي مزود متوافق مع OpenAI",
        taglineEn = "Any OpenAI-compatible endpoint"
    );

    companion object {
        fun fromId(id: String): AiProviderType =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: OPENAI
    }
}

enum class AppLanguage(val code: String) {
    AR("ar"),
    EN("en")
}

enum class AppThemeMode(val id: String) {
    PAPER("paper"),
    INK("ink")
}
