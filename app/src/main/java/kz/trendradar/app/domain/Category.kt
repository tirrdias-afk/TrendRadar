package kz.trendradar.app.domain

enum class Category { AI, STARTUP, SECURITY, DEV, SCIENCE, OTHER }

/**
 * Тақырып мәтінінен бағытты анықтайды.
 * Сөз толық сәйкес келуі керек: "AI" сөзі "maintain" ішінен табылмайды.
 * Бірнеше бағыт сәйкес келсе, тізімде бірінші тұрғаны таңдалады.
 */
object CategoryClassifier {

    private val rules: List<Pair<Category, Regex>> = listOf(
        Category.SECURITY to words(
            "security", "vulnerability", "vulnerabilities", "exploit", "exploits", "malware", "ransomware",
            "breach", "hacked", "cyberattack", "backdoor", "phishing", "zero-day", "cve", "encryption",
            "privacy", "surveillance", "compromised", "xss", "cryptographic", "password", "passwords",
        ),
        Category.STARTUP to words(
            "startup", "startups", "founder", "founders", "yc", "y combinator", "funding", "raises",
            "acquires", "acquired", "acquisition", "valuation", "ipo", "venture", "vc", "saas",
            "layoffs", "andreessen", "bootstrapped", "seed round", "invested", "investors",
        ),
        Category.AI to words(
            "ai", "llm", "llms", "gpt", "chatgpt", "openai", "anthropic", "claude", "opus", "sonnet",
            "gemini", "deepseek", "mistral", "qwen", "kimi", "llama", "machine learning", "neural",
            "language model", "language models", "decision model", "decision models", "agent", "agents",
            "agentic", "inference", "frontier model", "codex", "copilot", "transformer", "transformers",
            "reasoning", "chatbot", "chatbots", "glm", "nemotron", "interaction model",
        ),
        Category.DEV to words(
            "rust", "python", "javascript", "typescript", "java", "kotlin", "golang", "haskell", "c\\+\\+",
            "programming", "compiler", "code", "coding", "developer", "developers", "open source",
            "open-source", "github", "git", "linux", "database", "postgres", "postgresql", "sqlite", "sql",
            "api", "apis", "webassembly", "wasm", "browser", "kernel", "docker", "kubernetes", "css", "html",
            "software", "debugging", "library", "framework", "macos", "android", "ios", "webrtc", "raft",
            "operating system", "firefox", "chrome", "terminal",
        ),
        Category.SCIENCE to words(
            "science", "scientists", "research", "researchers", "study", "physics", "quantum", "space",
            "nasa", "spacex", "starship", "moon", "mars", "biology", "chemistry", "brain", "cancer",
            "energy", "solar", "battery", "batteries", "nuclear", "climate", "chip", "chips", "asml",
            "nvidia", "robot", "robots", "volcano", "vaccine", "math", "theorem", "medical",
        ),
    )

    fun classify(title: String): Category =
        rules.firstOrNull { (_, regex) -> regex.containsMatchIn(title) }?.first ?: Category.OTHER

    private fun words(vararg items: String): Regex =
        Regex("(?<![\\p{L}\\p{N}])(?:${items.joinToString("|")})(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
}
