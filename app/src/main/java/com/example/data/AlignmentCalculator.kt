package com.example.data

import com.example.data.model.BillComparison
import com.example.data.model.BillRecord
import com.example.data.model.RepAlignmentResult
import com.example.data.model.RepVotePosition
import com.example.data.model.Representative
import com.example.data.model.SpotlightMismatch
import com.example.data.model.UserVote
import com.example.data.model.VoteChoice
import kotlin.math.roundToInt

object AlignmentCalculator {

    fun calculateAll(
        delegation: List<Representative>,
        bills: List<BillRecord>,
        votes: Map<String, UserVote>
    ): List<RepAlignmentResult> {
        return delegation.map { rep ->
            calculateForRep(rep, bills, votes)
        }
    }

    fun calculateForRep(
        rep: Representative,
        bills: List<BillRecord>,
        votes: Map<String, UserVote>
    ): RepAlignmentResult {
        val comparisons = mutableListOf<BillComparison>()
        var weightedMatched = 0
        var weightedTotal = 0
        var matchedCount = 0
        var mismatchedCount = 0

        for (bill in bills) {
            val userVote = votes[bill.id] ?: continue
            if (userVote.choice == VoteChoice.SKIP) continue
            val repPos = bill.resolveVoteFor(rep)
            if (repPos == RepVotePosition.NO_RECORDED_VOTE) continue

            val isMatch = (userVote.choice == VoteChoice.YEA && repPos == RepVotePosition.YEA) ||
                (userVote.choice == VoteChoice.NAY && repPos == RepVotePosition.NAY)

            val weight = if (userVote.isHighPriority) 2 else 1
            weightedTotal += weight
            if (isMatch) {
                weightedMatched += weight
                matchedCount++
            } else {
                mismatchedCount++
            }

            comparisons.add(
                BillComparison(
                    bill = bill,
                    userChoice = userVote.choice,
                    isHighPriority = userVote.isHighPriority,
                    repPosition = repPos,
                    isMatch = isMatch
                )
            )
        }

        val percent = if (weightedTotal > 0) {
            ((weightedMatched.toDouble() / weightedTotal.toDouble()) * 100.0).roundToInt()
        } else {
            null
        }

        // Biggest mismatch prioritizes High Priority (2x) splits first
        val biggestMismatch = comparisons
            .filter { !it.isMatch }
            .sortedByDescending { if (it.isHighPriority) 1 else 0 }
            .firstOrNull()

        return RepAlignmentResult(
            rep = rep,
            alignmentPercent = percent,
            matchedCount = matchedCount,
            mismatchedCount = mismatchedCount,
            weightedMatchedPoints = weightedMatched,
            weightedTotalPoints = weightedTotal,
            comparisons = comparisons,
            biggestMismatch = biggestMismatch
        )
    }

    fun findBiggestOverallMismatch(results: List<RepAlignmentResult>): SpotlightMismatch? {
        val allMismatches = results.flatMap { result ->
            result.comparisons
                .filter { !it.isMatch }
                .map { SpotlightMismatch(result.rep, it) }
        }
        return allMismatches
            .sortedWith(
                compareByDescending<SpotlightMismatch> { if (it.comparison.isHighPriority) 1 else 0 }
                    .thenBy { results.firstOrNull { r -> r.rep.bioguideId == it.rep.bioguideId }?.alignmentPercent ?: 100 }
            )
            .firstOrNull()
    }
}
