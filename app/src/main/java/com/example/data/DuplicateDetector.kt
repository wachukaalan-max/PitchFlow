package com.example.data

object DuplicateDetector {
    /**
     * Groups potentially duplicate investors inside a project by normalized email (when present)
     * or by normalized firmName + contactName.
     */
    fun findDuplicateGroups(investors: List<Investor>): List<List<Investor>> {
        val parent = IntArray(investors.size) { it }
        fun find(x: Int): Int {
            var curr = x
            while (parent[curr] != curr) {
                parent[curr] = parent[parent[curr]]
                curr = parent[curr]
            }
            return curr
        }
        fun union(a: Int, b: Int) {
            val ra = find(a)
            val rb = find(b)
            if (ra != rb) parent[rb] = ra
        }

        val emailIndex = mutableMapOf<String, Int>()
        val nameFirmIndex = mutableMapOf<String, Int>()
        val firmOnlyIndex = mutableMapOf<String, Int>()

        investors.forEachIndexed { idx, inv ->
            val email = inv.email.trim().lowercase()
            val firm = inv.firmName.trim().lowercase().replace(Regex("[^a-z0-9]"), "")
            val contact = inv.contactName.trim().lowercase().replace(Regex("[^a-z0-9]"), "")

            if (email.length >= 4 && "@" in email) {
                val prev = emailIndex.putIfAbsent(email, idx)
                if (prev != null) union(prev, idx)
            }
            if (firm.isNotEmpty() && contact.isNotEmpty()) {
                val key = "$firm::$contact"
                val prev = nameFirmIndex.putIfAbsent(key, idx)
                if (prev != null) union(prev, idx)
            } else if (firm.length >= 3) {
                val prev = firmOnlyIndex.putIfAbsent(firm, idx)
                if (prev != null) union(prev, idx)
            }
        }

        return investors.indices
            .groupBy { find(it) }
            .values
            .filter { it.size > 1 }
            .map { indices -> indices.map { investors[it] } }
    }

    /**
     * Merges non-empty metadata, highest fitScore, highest commitment amount, and notes into
     * the chosen primary investor record.
     */
    fun buildMergedRecord(primary: Investor, others: List<Investor>): Investor {
        val all = listOf(primary) + others
        val mergedNotes = all.map { it.notesSummary.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString("\n• ")
        val strongestCommitment = all.maxByOrNull { it.commitmentAmount } ?: primary
        return primary.copy(
            contactName = primary.contactName.ifBlank { others.firstOrNull { it.contactName.isNotBlank() }?.contactName.orEmpty() },
            email = primary.email.ifBlank { others.firstOrNull { it.email.isNotBlank() }?.email.orEmpty() },
            role = primary.role.ifBlank { others.firstOrNull { it.role.isNotBlank() }?.role.orEmpty() },
            websiteUrl = primary.websiteUrl.ifBlank { others.firstOrNull { it.websiteUrl.isNotBlank() }?.websiteUrl.orEmpty() },
            industryFocus = primary.industryFocus.ifBlank { others.firstOrNull { it.industryFocus.isNotBlank() }?.industryFocus.orEmpty() },
            pastInvestments = primary.pastInvestments.ifBlank { others.firstOrNull { it.pastInvestments.isNotBlank() }?.pastInvestments.orEmpty() },
            checkSizeRange = primary.checkSizeRange.ifBlank { others.firstOrNull { it.checkSizeRange.isNotBlank() }?.checkSizeRange.orEmpty() },
            geography = primary.geography.ifBlank { others.firstOrNull { it.geography.isNotBlank() }?.geography.orEmpty() },
            fitScore = all.maxOf { it.fitScore },
            commitmentAmount = strongestCommitment.commitmentAmount,
            commitmentStatus = if (strongestCommitment.commitmentAmount > primary.commitmentAmount) {
                strongestCommitment.commitmentStatus
            } else primary.commitmentStatus,
            doNotContact = all.any { it.doNotContact },
            notesSummary = mergedNotes
        )
    }
}
