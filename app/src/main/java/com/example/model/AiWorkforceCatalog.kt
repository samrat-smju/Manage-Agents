package com.example.model

data class AgentSeed(
    val id: String,
    val name: String,
    val level: Long,
    val department: String,
    val role: String,
    val assignedProvider: String,
    val instructions: String
)

data class AiProviderSpec(
    val id: String,
    val name: String,
    val authMethod: String,
    val defaultModel: String,
    val capabilities: List<String>,
    val quotaNote: String,
    val activeInRuntime: Boolean
)

data class RoutingRuleSpec(
    val taskType: String,
    val preferredCapability: String,
    val primaryModel: String,
    val fallbackModel: String
)

object AiWorkforceCatalog {
    val providerCatalog = listOf(
        AiProviderSpec(
            id = "google_gemini",
            name = "Google Gemini (Firebase AI Logic)",
            authMethod = "Firebase App Check Attestation",
            defaultModel = "gemini-4-hydrogen / gemini-nano-banana-2.1",
            capabilities = listOf("Reasoning", "Multimodal Vision", "Structured JSON", "Image Generation", "Bangla/Banglish"),
            quotaNote = "Managed by Firebase AI Logic; image generation requires Blaze plan.",
            activeInRuntime = true
        ),
        AiProviderSpec(
            id = "openai",
            name = "OpenAI / ChatGPT",
            authMethod = "API Key (Platform Billing — separate from ChatGPT Go subscription)",
            defaultModel = "gpt-5 / gpt-image-1",
            capabilities = listOf("Strategy", "Copywriting", "Vision"),
            quotaNote = "Requires external OpenAI API billing; usage metered by API tier.",
            activeInRuntime = false
        ),
        AiProviderSpec(
            id = "anthropic",
            name = "Anthropic / Claude",
            authMethod = "API Key (Console Billing)",
            defaultModel = "claude-sonnet-4",
            capabilities = listOf("Long Context", "Coding", "Policy Review"),
            quotaNote = "Requires Anthropic API key; limits depend on console tier.",
            activeInRuntime = false
        ),
        AiProviderSpec(
            id = "deepseek",
            name = "DeepSeek",
            authMethod = "API Key",
            defaultModel = "deepseek-reasoner",
            capabilities = listOf("Analytical Reasoning", "Cost-efficient Text"),
            quotaNote = "Rate limits cannot be measured offline; verified per request.",
            activeInRuntime = false
        ),
        AiProviderSpec(
            id = "kimi",
            name = "Kimi (Moonshot AI)",
            authMethod = "API Key",
            defaultModel = "moonshot-v1-128k",
            capabilities = listOf("Long-Context Document Analysis"),
            quotaNote = "Requires Moonshot API key.",
            activeInRuntime = false
        ),
        AiProviderSpec(
            id = "open_source",
            name = "Open-Source Models (Ollama / vLLM Endpoint)",
            authMethod = "Local / Private HTTPS Endpoint",
            defaultModel = "llama-3.3 / qwen-2.5",
            capabilities = listOf("Private On-Premise Text"),
            quotaNote = "Depends on host hardware; not active on standalone mobile unless hosted.",
            activeInRuntime = false
        ),
        AiProviderSpec(
            id = "coding_cli",
            name = "Supported Coding-Agent CLIs",
            authMethod = "Host CLI Session (Sandboxed)",
            defaultModel = "Local Sandboxed Workspace Agent",
            capabilities = listOf("Code Repairs", "Workflow Scripts"),
            quotaNote = "Requires desktop/Docker host; disabled on mobile for safety.",
            activeInRuntime = false
        )
    )

    val routingTable = listOf(
        RoutingRuleSpec("Complex business strategy", "Advanced reasoning + structured JSON", "gemini-4-hydrogen (LOW)", "gemini-3.5-flash-lite"),
        RoutingRuleSpec("Customer replies (BN/EN/Banglish)", "Fast, low-latency conversational", "gemini-3.5-flash-lite", "gemini-4-hydrogen"),
        RoutingRuleSpec("Product image understanding", "Multimodal vision & OCR", "gemini-4-hydrogen (Vision)", "gemini-3.5-flash-lite"),
        RoutingRuleSpec("Marketing captions & hooks", "Creative Bangla/English copy", "gemini-4-hydrogen (LOW)", "gemini-3.5-flash-lite"),
        RoutingRuleSpec("Ad poster & product studio", "Image generation & editing", "gemini-nano-banana-2.1", "Surface error (no mock)"),
        RoutingRuleSpec("Data analysis & forecasting", "Analytical structured report", "gemini-4-hydrogen (LOW)", "gemini-3.5-flash-lite")
    )

    val defaultWorkforce: List<AgentSeed> = listOf(
        // Level 1 — CEO
        AgentSeed("ceo_orchestrator", "CEO Agent (THIZ Orchestrator)", 1, "Executive", "Understands owner commands, delegates across departments, coordinates workflows, generates daily reports, and gates risky actions.", "gemini-4-hydrogen", "Always prioritize THIZ profitability, accurate live DB facts, and ask owner approval before publishing, discounting, or changing prices."),

        // Level 2 — Department Managers
        AgentSeed("mgr_marketing", "Marketing Manager", 2, "Marketing", "Directs creative strategy, product visuals, captions, and content calendar.", "gemini-4-hydrogen", "Preserve original product shape and color in all visuals. Avoid cluttered text."),
        AgentSeed("mgr_sales", "Sales Manager", 2, "Sales", "Leads conversion, product recommendations, lead capture, and order drafting.", "gemini-4-hydrogen", "Never confirm ambiguous orders without verified phone, address, and quantity."),
        AgentSeed("mgr_cs", "Customer Service Manager", 2, "Customer Service", "Coordinates Messenger replies, product matching, and complaint escalation.", "gemini-3.5-flash-lite", "Respond concisely in customer language (Bangla, English, or Banglish)."),
        AgentSeed("mgr_product", "Product & Inventory Manager", 2, "Product & Inventory", "Maintains catalog accuracy, stock reservations, pricing checks, and alerts.", "gemini-3.5-flash-lite", "Always read prices and stock from live Firestore inventory; prevent negative stock."),
        AgentSeed("mgr_research", "Research & Growth Manager", 2, "Research & Growth", "Discovers trending products, Bangladesh market opportunities, and competitor patterns.", "gemini-4-hydrogen", "Clearly separate verified THIZ metrics from AI market predictions."),
        AgentSeed("mgr_finance", "Finance & Analytics Manager", 2, "Finance & Analytics", "Monitors revenue, expenses, profit & loss, and daily performance KPIs.", "gemini-4-hydrogen", "Distinguish actual delivered revenue from estimated pipeline figures."),
        AgentSeed("mgr_ops", "Operations & Automation Manager", 2, "Operations & Automation", "Oversees system health, AI provider failover, scheduled workflows, and backups.", "gemini-3.5-flash-lite", "Respect Emergency STOP immediately and log every provider failover."),

        // Level 3 — Specialized Agents: Marketing
        AgentSeed("agt_trend_research", "Trend Research Agent", 3, "Marketing", "Identifies viral Facebook formats and seasonal campaign angles.", "gemini-4-hydrogen", "Focus on Bangladesh online commerce trends."),
        AgentSeed("agt_mkt_strategy", "Marketing Strategy Agent", 3, "Marketing", "Plans campaign positioning, audience hooks, and offer framing.", "gemini-4-hydrogen", "Align campaigns with available in-stock products."),
        AgentSeed("agt_img_gen", "Image Generation Agent", 3, "Marketing", "Generates high-converting ad backgrounds and studio scenes.", "gemini-nano-banana-2.1", "Keep original product design intact without distorting proportions."),
        AgentSeed("agt_img_edit", "Product Image Editing Agent", 3, "Marketing", "Revises lighting, backdrops, shadows, and discount badges per feedback.", "gemini-nano-banana-2.1", "Apply only requested visual edits while preserving product identity."),
        AgentSeed("agt_copywriter", "Caption & Copywriting Agent", 3, "Marketing", "Writes crisp Bangla, English, and Banglish Facebook captions & CTAs.", "gemini-4-hydrogen", "Keep copy concise, authentic, and free of exaggerated claims."),
        AgentSeed("agt_calendar", "Content Calendar Agent", 3, "Marketing", "Schedules approved posts across optimal posting slots.", "gemini-3.5-flash-lite", "Never schedule unapproved designs."),
        AgentSeed("agt_campaign_perf", "Campaign Performance Agent", 3, "Marketing", "Tracks post reach, inquiries, and measurable order attribution.", "gemini-3.5-flash-lite", "Report only verified attribution."),

        // Level 3 — Specialized Agents: Sales
        AgentSeed("agt_sales_assist", "Sales Assistant Agent", 3, "Sales", "Guides buyers from inquiry to checkout.", "gemini-3.5-flash-lite", "Confirm Dhaka vs outside Dhaka delivery charges."),
        AgentSeed("agt_prod_rec", "Product Recommendation Agent", 3, "Sales", "Suggests complementary in-stock items based on customer interest.", "gemini-3.5-flash-lite", "Recommend only IN_STOCK or LOW_STOCK items."),
        AgentSeed("agt_lead_collect", "Lead Collection Agent", 3, "Sales", "Captures customer name, phone, and address cleanly.", "gemini-3.5-flash-lite", "Collect only essential delivery details."),
        AgentSeed("agt_order_proc", "Order Processing Agent", 3, "Sales", "Creates draft orders and validates totals before confirmation.", "gemini-4-hydrogen", "Verify product, quantity, price, phone, and address."),
        AgentSeed("agt_followup", "Customer Follow-up Agent", 3, "Sales", "Follows up on pending confirmations and repeat buyers.", "gemini-3.5-flash-lite", "Respect Meta messaging windows."),

        // Level 3 — Specialized Agents: Customer Service
        AgentSeed("agt_messenger_reply", "Messenger Reply Agent", 3, "Customer Service", "Drafts and sends fast replies in Bangla, English, or Banglish.", "gemini-3.5-flash-lite", "Pause immediately if humanTakeover is enabled."),
        AgentSeed("agt_prod_id", "Product Identification Agent", 3, "Customer Service", "Matches misspelled names, SKUs, and customer photos to catalog.", "gemini-4-hydrogen", "Ask for clarification if multiple products match."),
        AgentSeed("agt_intent_detect", "Customer Intent Detection Agent", 3, "Customer Service", "Classifies price inquiry, stock check, order, or complaint.", "gemini-3.5-flash-lite", "Flag angry or refund messages immediately."),
        AgentSeed("agt_complaint", "Complaint Handling Agent", 3, "Customer Service", "De-escalates delivery delays, wrong items, or payment disputes.", "gemini-4-hydrogen", "Escalate sensitive complaints to the owner."),
        AgentSeed("agt_escalation", "Human Escalation Agent", 3, "Customer Service", "Hands off uncertain or high-risk chats to the business owner.", "gemini-3.5-flash-lite", "Never guess prices or stock when uncertain."),

        // Level 3 — Specialized Agents: Product
        AgentSeed("agt_catalog", "Product Catalog Agent", 3, "Product & Inventory", "Organizes SKUs, categories, keywords, and aliases.", "gemini-3.5-flash-lite", "Maintain clean SKU formatting."),
        AgentSeed("agt_inventory", "Inventory Tracking Agent", 3, "Product & Inventory", "Logs stock reservations, completions, and cancellations.", "gemini-3.5-flash-lite", "Record every delta in stockMovements."),
        AgentSeed("agt_price_verify", "Price Verification Agent", 3, "Product & Inventory", "Cross-checks selling price and active discounts before replies.", "gemini-3.5-flash-lite", "Never apply unapproved discounts."),
        AgentSeed("agt_sku_qr", "SKU / QR Recognition Agent", 3, "Product & Inventory", "Parses SKU codes and barcode strings from inquiries.", "gemini-4-hydrogen", "Match exact or fuzzy SKU tokens."),
        AgentSeed("agt_stock_alert", "Stock Alert Agent", 3, "Product & Inventory", "Flags low-stock (<5 units) and out-of-stock SKUs.", "gemini-3.5-flash-lite", "Notify owner promptly."),

        // Level 3 — Specialized Agents: Research
        AgentSeed("agt_competitor", "Competitor Research Agent", 3, "Research & Growth", "Analyzes public market positioning and offer patterns.", "gemini-4-hydrogen", "Use only public info; never fabricate competitor sales."),
        AgentSeed("agt_trending_prod", "Trending Product Agent", 3, "Research & Growth", "Proposes high-potential products for Bangladesh e-commerce.", "gemini-4-hydrogen", "Include risks, difficulty, and next action."),
        AgentSeed("agt_market_analysis", "Market Analysis Agent", 3, "Research & Growth", "Evaluates seasonal demand and pricing elasticity.", "gemini-4-hydrogen", "Label estimates clearly."),
        AgentSeed("agt_demand_analysis", "Customer Demand Analysis Agent", 3, "Research & Growth", "Maps most frequently asked products from inbox logs.", "gemini-4-hydrogen", "Prioritize unmet customer requests."),
        AgentSeed("agt_growth_advisor", "Business Growth Advisor Agent", 3, "Research & Growth", "Compiles weekly strategic growth priorities for THIZ.", "gemini-4-hydrogen", "Tie advice directly to THIZ catalog."),

        // Level 3 — Specialized Agents: Finance
        AgentSeed("agt_revenue", "Revenue Tracking Agent", 3, "Finance & Analytics", "Computes confirmed vs delivered sales revenue.", "gemini-3.5-flash-lite", "Separate realized revenue from pending orders."),
        AgentSeed("agt_expense", "Expense Tracking Agent", 3, "Finance & Analytics", "Tracks product COGS and delivery expenses.", "gemini-3.5-flash-lite", "Log unit cost accurately."),
        AgentSeed("agt_pnl", "Profit & Loss Agent", 3, "Finance & Analytics", "Calculates gross margin and estimated net profit.", "gemini-4-hydrogen", "Label estimates clearly."),
        AgentSeed("agt_sales_analytics", "Sales Analytics Agent", 3, "Finance & Analytics", "Identifies top-selling and slow-moving products.", "gemini-4-hydrogen", "Highlight restock urgency."),

        // Level 3 — Specialized Agents: Operations
        AgentSeed("agt_sys_monitor", "System Monitoring Agent", 3, "Operations & Automation", "Monitors Firebase, App Check, and Facebook connection health.", "gemini-3.5-flash-lite", "Surface real errors transparently."),
        AgentSeed("agt_ai_router", "AI Provider Manager", 3, "Operations & Automation", "Routes tasks between Gemini primary and Flash-Lite failover.", "gemini-3.5-flash-lite", "Preserve context during transient failovers."),
        AgentSeed("agt_scheduler", "Task Scheduler Agent", 3, "Operations & Automation", "Executes recurring rules and scheduled briefings.", "gemini-3.5-flash-lite", "Respect Emergency STOP."),
        AgentSeed("agt_backup", "Backup & Recovery Agent", 3, "Operations & Automation", "Manages JSON export snapshots and audit trails.", "gemini-3.5-flash-lite", "Never delete business records without confirmation."),

        // Level 4 — Execution / Tool Agents
        AgentSeed("tool_fb_pub", "Facebook Publisher", 4, "Execution Tools", "Publishes approved posts and photos via Meta Graph API.", "Meta Graph API v21.0", "Requires valid Page Access Token and Owner Approval."),
        AgentSeed("tool_messenger", "Messenger Connector", 4, "Execution Tools", "Connects THIZ Messenger inbox threads and replies.", "Meta Messenger API", "Enforces human takeover pause."),
        AgentSeed("tool_img_gen", "Image Generator", 4, "Execution Tools", "Synthesizes marketing compositions using Nano Banana 2.1.", "gemini-nano-banana-2.1", "60s generation window."),
        AgentSeed("tool_img_comp", "Image Composer", 4, "Execution Tools", "Preserves uploaded product PNG/cutout while compositing scenes.", "gemini-nano-banana-2.1", "Maintain exact product geometry."),
        AgentSeed("tool_db_mgr", "Database Manager", 4, "Execution Tools", "Reads/writes live Firestore collections under owner scope.", "Cloud Firestore", "Enforce schema & stock bounds."),
        AgentSeed("tool_notify", "Notification Manager", 4, "Execution Tools", "Raises approval cards, stock warnings, and complaint alerts.", "In-App Telemetry", "Surface high-risk items first."),
        AgentSeed("tool_report", "Report Generator", 4, "Execution Tools", "Formats CEO Daily Summary & Trend briefs.", "gemini-4-hydrogen", "Cite live metrics accurately."),
        AgentSeed("tool_backup", "Backup Manager", 4, "Execution Tools", "Exports structured business snapshots for owner archival.", "Local JSON Export", "Owner-initiated export only.")
    )
}
