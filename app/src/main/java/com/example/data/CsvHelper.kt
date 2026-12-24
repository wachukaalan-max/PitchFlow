package com.example.data

object CsvHelper {
    fun escape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }

    fun exportProjectCsv(
        project: Project,
        investors: List<Investor>,
        stageMap: Map<String, String>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Project,Firm Name,Contact Name,Email,Role,Stage,Fit Score,Response Status,Commitment Status,Commitment Amount,Industry Focus,Check Size,Geography,Past Investments,Website,Do Not Contact")
        investors.forEach { inv ->
            sb.appendLine(
                listOf(
                    project.name,
                    inv.firmName,
                    inv.contactName,
                    inv.email,
                    inv.role,
                    stageMap[inv.stageId] ?: inv.stageId,
                    inv.fitScore.toString(),
                    inv.responseStatus,
                    inv.commitmentStatus,
                    inv.commitmentAmount.toString(),
                    inv.industryFocus,
                    inv.checkSizeRange,
                    inv.geography,
                    inv.pastInvestments,
                    inv.websiteUrl,
                    inv.doNotContact.toString()
                ).joinToString(",") { escape(it) }
            )
        }
        return sb.toString()
    }

    fun exportCampaignMetricsCsv(
        project: Project,
        campaigns: List<Campaign>,
        recipients: List<CampaignRecipient>
    ): String {
        val sb = StringBuilder()
        val campMap = campaigns.associateBy { it.id }
        sb.appendLine("Project,Campaign,Investor,Firm,Email,Delivery Status,Opened,Clicked,Replied,Response Status,Subject")
        recipients.forEach { r ->
            sb.appendLine(
                listOf(
                    project.name,
                    campMap[r.campaignId]?.name ?: r.campaignId,
                    r.investorName,
                    r.firmName,
                    r.email,
                    r.deliveryStatus,
                    r.opened.toString(),
                    r.clicked.toString(),
                    r.replied.toString(),
                    r.responseStatus,
                    r.renderedSubject
                ).joinToString(",") { escape(it) }
            )
        }
        return sb.toString()
    }

    fun parseCsv(rawCsv: String): Pair<List<String>, List<List<String>>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < rawCsv.length) {
            val c = rawCsv[i]
            when {
                inQuotes -> {
                    if (c == '"') {
                        if (i + 1 < rawCsv.length && rawCsv[i + 1] == '"') {
                            currentField.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        currentField.append(c)
                    }
                }
                c == '"' -> inQuotes = true
                c == ',' -> {
                    currentRow.add(currentField.toString().trim())
                    currentField.setLength(0)
                }
                c == '\n' -> {
                    currentRow.add(currentField.toString().trim())
                    currentField.setLength(0)
                    if (currentRow.any { it.isNotEmpty() }) rows.add(currentRow.toList())
                    currentRow.clear()
                }
                c == '\r' -> Unit
                else -> currentField.append(c)
            }
            i++
        }
        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString().trim())
            if (currentRow.any { it.isNotEmpty() }) rows.add(currentRow.toList())
        }
        if (rows.isEmpty()) return emptyList<String>() to emptyList()
        return rows.first() to rows.drop(1)
    }
}
