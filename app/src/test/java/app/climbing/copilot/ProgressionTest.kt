package app.climbing.copilot

import app.climbing.copilot.data.*
import app.climbing.copilot.domain.*
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class ProgressionTest {
    private fun climb(grade: Int=0,tries: Int=1,sent: Boolean=true,prior: Prior=Prior.NEW) =
        Climb(sessionId=1,grade=grade,attempts=tries,sent=sent,prior=prior,created=0)
    private fun visit(id: Long,vararg climbs: Climb,gym: Long=1,minutes: Int=60) =
        Visit(ClimbingSession(id,gym,id*86400000,id*86400000+minutes*60000),climbs.toList())

    @Test fun flashNeedsAllThreeFacts() {
        for(p in Prior.entries) for(sent in listOf(true,false)) for(n in listOf(1,2))
            assertEquals(p==Prior.NEW && sent && n==1,climb(tries=n,sent=sent,prior=p).flash)
    }
    @Test fun gradesSortFromVBThroughV17() {
        assertEquals(listOf("VB","V0","V2","V9","V10","V17"),listOf(10,-1,0,17,9,2).sorted().map(::gradeLabel))
        assertEquals(19,grades.count());assertEquals("—",gradeLabel(null))
    }
    @Test fun statsDistinguishProblemsAttemptsAndSends() {
        val s=stats(listOf(climb(-1),climb(10,4),climb(17,8,false),climb(9,1,true,Prior.PREVIOUS)))
        assertEquals(4,s.problems);assertEquals(3,s.sends);assertEquals(1,s.flashes);assertEquals(14L,s.attempts)
        assertEquals(75,s.rate);assertEquals(2.0,s.average,0.001);assertEquals(10,s.best)
    }
    @Test fun noDataHasSafeDenominators() {
        val s=stats(emptyList());assertEquals(0,s.rate);assertEquals(0.0,s.average,0.0);assertNull(s.best)
        assertTrue(evaluate(emptyList()).unlocks.isEmpty());assertEquals(0,evaluate(listOf(visit(1))).xp)
    }
    @Test fun xpIncludesSinglePersonalBestAndConfirmedFlashes() {
        val b=evaluate(listOf(visit(1,climb(-1),climb(0),climb(2,2),climb(3,7,false))))
        assertEquals(90,b.xp);assertTrue(b.rewards.getValue(1).personalBest)
    }
    @Test fun failedAttemptsOnlyEarnSessionParticipation() {
        assertEquals(20,evaluate(listOf(visit(1,climb(2,9,false)))).xp)
    }
    @Test fun activeSessionCannotAffectRewards() {
        val v=visit(1,climb(17));assertEquals(0,evaluate(listOf(v.copy(session=v.session.copy(end=null)))).xp)
    }
    @Test fun personalBestUsesNumericOrderAndStrictImprovement() {
        val results=evaluate(listOf(visit(3,climb(10)),visit(2,climb(9)),visit(1,climb(9))))
        assertEquals(listOf(true,false,true),results.rewards.values.map { it.personalBest })
        assertEquals(165,results.xp)
    }
    @Test fun levelBoundariesAndRemainingXp() {
        assertEquals(Level(1,0,100),level(0));assertEquals(1,level(99).remaining)
        assertEquals(Level(2,0,150),level(100));assertEquals(Level(3,0,200),level(250))
        assertEquals(Level(4,1,250),level(451))
    }
    @Test fun editsAndDeletionMoveRewardsAndUnlockDates() {
        val one=visit(1,climb(4));val two=visit(2,climb(3))
        val original=evaluate(listOf(one,two));assertEquals(35,original.rewards.getValue(2).xp)
        val edited=evaluate(listOf(visit(1,climb(2)),two))
        assertEquals(65,edited.rewards.getValue(2).xp);assertFalse("v4" in edited.unlocks)
        assertEquals(two.session.end,edited.unlocks["v3"])
        val removed=evaluate(listOf(two));assertEquals(65,removed.xp);assertEquals(two.session.end,removed.unlocks["session1"])
        assertEquals(removed,evaluate(listOf(two)))
    }
    @Test fun achievementThresholdsAndStableDates() {
        val visits=(1L..25).map { n->visit(n,climb(5,10),climb(2),climb(1),climb(0),gym=n%3,minutes=120) }
        val result=evaluate(visits)
        for(key in listOf("session1","session5","session10","session25","send1","send50","send100","flash1","flash10","gym3","time120","tries10","v1","v2","v3","v4","v5","level5"))
            assertTrue(key,key in result.unlocks)
        assertEquals(visits[4].session.end,result.unlocks["session5"])
        assertEquals(visits[24].session.end,result.unlocks["send100"])
        assertEquals(20,badges.size);assertEquals(20,badges.distinctBy { it.key }.size)
        for(n in listOf(5,10,20)) { val badge=badges.single { it.key=="level$n" };assertEquals(n,badge.count(Milestones(level=n))) }
    }
    @Test fun equalCompletionTimesUseStableIdOrder() {
        val first=visit(1,climb(3));val second=first.copy(session=first.session.copy(id=2))
        assertEquals(65,evaluate(listOf(second,first)).rewards.getValue(1).xp)
    }
    @Test fun weeklyBucketsKeepZerosAndCarryHighestGradeAfterFirstSend() {
        val start=LocalDate.ofEpochDay(0)
        val b=trendBuckets(listOf(visit(1,climb(-1)),visit(3,climb(10))),start,start.plusDays(6),ZoneOffset.UTC)
        assertEquals(listOf(0,1,0,1,0,0,0),b.map { it.sessions })
        assertEquals(listOf(null,-1,-1,10,10,10,10),b.map { it.best })
        assertEquals(2,b.sumOf { it.sends })
    }
}
