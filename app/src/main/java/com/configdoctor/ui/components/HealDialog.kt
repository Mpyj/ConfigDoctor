if (showHealDialog && diagnosisResult != null) {
    HealModeDialog(
        onDismiss = { showHealDialog = false },
        onQuick = {
            // ترمیم سریع با خروجی VLESS
            showHealDialog = false
            isHealing = true
            healingProgressList = emptyList()
            addProgress("شروع ترمیم سریع...")
            scope.launch {
                val res = diagnosisResult!!
                val healedConfig = Diagnostician.healConfig(activity, res.config, Diagnostician.HealMode.QUICK) { p -> addProgress(p) }
                if (healedConfig != null) {
                    healedLink = ConfigParserFactory.buildLink(healedConfig)
                    // ذخیره تاریخچه...
                } else { errorText = "No healthy path found." }
                isHealing = false
            }
        },
        onDeep = {
            // ترمیم کامل با خروجی VLESS
            showHealDialog = false
            isHealing = true
            healingProgressList = emptyList()
            addProgress("شروع ترمیم کامل...")
            scope.launch {
                val res = diagnosisResult!!
                val healedConfig = Diagnostician.healConfig(activity, res.config, Diagnostician.HealMode.DEEP) { p -> addProgress(p) }
                if (healedConfig != null) {
                    healedLink = ConfigParserFactory.buildLink(healedConfig)
                    // ذخیره تاریخچه...
                } else { errorText = "No healthy path found." }
                isHealing = false
            }
        },
        isJsonInput = isJsonInput,
        onQuickJson = {
            // ترمیم سریع با خروجی JSON
            showHealDialog = false
            isHealing = true
            healingProgressList = emptyList()
            addProgress("شروع ترمیم سریع (JSON)...")
            scope.launch {
                val res = diagnosisResult!!
                val healedConfig = Diagnostician.healConfig(activity, res.config, Diagnostician.HealMode.QUICK) { p -> addProgress(p) }
                if (healedConfig != null) {
                    healedJson = JsonConfigBuilder.buildJsonFromConfig(healedConfig)
                    healedLink = ConfigParserFactory.buildLink(healedConfig) // برای نمایش همزمان
                    // ذخیره تاریخچه...
                } else { errorText = "No healthy path found." }
                isHealing = false
            }
        },
        onDeepJson = {
            // ترمیم کامل با خروجی JSON
            showHealDialog = false
            isHealing = true
            healingProgressList = emptyList()
            addProgress("شروع ترمیم کامل (JSON)...")
            scope.launch {
                val res = diagnosisResult!!
                val healedConfig = Diagnostician.healConfig(activity, res.config, Diagnostician.HealMode.DEEP) { p -> addProgress(p) }
                if (healedConfig != null) {
                    healedJson = JsonConfigBuilder.buildJsonFromConfig(healedConfig)
                    healedLink = ConfigParserFactory.buildLink(healedConfig)
                    // ذخیره تاریخچه...
                } else { errorText = "No healthy path found." }
                isHealing = false
            }
        }
    )
}