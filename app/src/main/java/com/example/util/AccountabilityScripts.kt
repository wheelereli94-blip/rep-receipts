package com.example.util

import com.example.data.model.RepAlignmentResult
import com.example.data.model.ResolvedLocation

object AccountabilityScripts {

    fun buildPhoneScript(result: RepAlignmentResult, location: ResolvedLocation): String {
        val rep = result.rep
        val mismatches = result.comparisons.filter { !it.isMatch }
            .sortedByDescending { if (it.isHighPriority) 1 else 0 }
            .take(3)

        return buildString {
            appendLine("Hello, my name is [Your Name], and I am a constituent from ${location.stateName} (${location.districtTag}).")
            appendLine()
            if (mismatches.isNotEmpty()) {
                appendLine("I am calling ${rep.shortTitleName}'s office to share my views on recent Congressional roll-call votes where my position differed from the office's vote:")
                appendLine()
                mismatches.forEach { m ->
                    val priorityTag = if (m.isHighPriority) " (a top priority for me)" else ""
                    appendLine("• ${m.bill.billNumber} (${m.bill.shortTitle})$priorityTag: I would have voted ${m.userChoice.name}, while ${rep.shortTitleName} voted ${m.repPosition.label}.")
                }
                appendLine()
                append("Could you please record my constituent feedback and let me know how ${rep.shortTitleName} plans to address these issues in upcoming votes? Thank you for your time.")
            } else {
                appendLine("I am calling ${rep.shortTitleName}'s office to thank them for aligning with my views on the Congressional bills I reviewed today, including ${result.comparisons.firstOrNull()?.bill?.billNumber ?: "recent legislation"}.")
                appendLine()
                append("Please pass along my appreciation to ${rep.shortTitleName}. Thank you.")
            }
        }
    }

    fun buildEmailTemplate(result: RepAlignmentResult, location: ResolvedLocation): String {
        val rep = result.rep
        val mismatches = result.comparisons.filter { !it.isMatch }
            .sortedByDescending { if (it.isHighPriority) 1 else 0 }

        val subjectBill = mismatches.firstOrNull()?.bill?.billNumber ?: "Recent Congressional Roll-Call Votes"
        return buildString {
            appendLine("Subject: Constituent Feedback from ${location.districtTag} Regarding $subjectBill")
            appendLine()
            appendLine("Dear ${rep.chamber.label} ${rep.fullName},")
            appendLine()
            appendLine("As a constituent in ${location.stateName} (${location.districtTag}), I recently reviewed your Congressional roll-call voting record on major federal legislation.")
            appendLine()
            if (mismatches.isNotEmpty()) {
                appendLine("I am writing respectfully to express concern regarding the following votes where your recorded vote diverged from my position:")
                appendLine()
                mismatches.forEach { m ->
                    val star = if (m.isHighPriority) " [High Priority]" else ""
                    appendLine("- ${m.bill.billNumber} — ${m.bill.shortTitle}$star")
                    appendLine("  My position: ${m.userChoice.name} | Your recorded vote: ${m.repPosition.label}")
                }
                appendLine()
                appendLine("I would appreciate a written response explaining your vote on these bills and how you plan to represent our district's priorities going forward.")
            } else {
                appendLine("I wanted to share my appreciation that your recorded votes aligned with my positions across the bills I reviewed. Please continue prioritizing transparent, accountable representation for our community.")
            }
            appendLine()
            appendLine("Sincerely,")
            appendLine("[Your Full Name]")
            append("[Your City, ${location.stateCode} & ZIP Code]")
        }
    }
}
