package com.example.laurierpathway;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.laurierpathway.controller.DegreeProgressCalculator;
import com.example.laurierpathway.controller.DegreeProgressCalculator.Result;
import com.example.laurierpathway.data.model.Course;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DegreeProgressCalculatorTest {

    private static final double DELTA = 0.0001;

    private static List<Course> dataAnalytics() {
        return Arrays.asList(
                new Course("CP104", "Introduction to Programming", 0.5),
                new Course("CP164", "Data Structures I", 0.5),
                new Course("MA122", "Introductory Linear Algebra", 0.5),
                new Course("ST230", "Probability and Statistics for Science", 0.5),
                new Course("DATA200", "Data Analytics", 0.5),
                new Course("CP321", "Data Visualization", 0.5));
    }

    private static Set<String> set(String... codes) {
        return new HashSet<>(Arrays.asList(codes));
    }

    @Test
    public void nothingCompleted_allCreditsRemain() {
        Result r = DegreeProgressCalculator.calculate(3.0, dataAnalytics(), Collections.<String>emptySet());
        assertEquals(0.0, r.completedCredits, DELTA);
        assertEquals(3.0, r.remainingCredits, DELTA);
        assertEquals(0, r.percent);
        assertEquals(6, r.remainingCourses.size());
        assertFalse(r.isComplete());
    }

    @Test
    public void seededCompletedCourses_giveFiftyPercent() {
        Result r = DegreeProgressCalculator.calculate(3.0, dataAnalytics(), set("CP104", "CP164", "MA122"));
        assertEquals(1.5, r.completedCredits, DELTA);
        assertEquals(1.5, r.remainingCredits, DELTA);
        assertEquals(3, r.completedCourses);
        assertEquals(3, r.remainingCourses.size());
        assertEquals(50, r.percent);
        assertEquals("ST230", r.remainingCourses.get(0).courseCode);
    }

    @Test
    public void everyCourseCompleted_isComplete() {
        Result r = DegreeProgressCalculator.calculate(3.0, dataAnalytics(),
                set("CP104", "CP164", "MA122", "ST230", "DATA200", "CP321"));
        assertEquals(100, r.percent);
        assertEquals(0.0, r.remainingCredits, DELTA);
        assertTrue(r.isComplete());
    }

    @Test
    public void sharedCourse_creditsEveryProgramThatListsIt() {
        // CP104 is in both Data Analytics and Software Engineering.
        List<Course> softwareEng = Arrays.asList(
                new Course("CP104", "Introduction to Programming", 0.5),
                new Course("CP213", "OOP", 0.5));
        Set<String> completed = set("CP104");

        Result a = DegreeProgressCalculator.calculate(3.0, dataAnalytics(), completed);
        Result b = DegreeProgressCalculator.calculate(1.0, softwareEng, completed);

        assertEquals(0.5, a.completedCredits, DELTA);
        assertEquals(0.5, b.completedCredits, DELTA);
        assertEquals(50, b.percent);
    }

    @Test
    public void completedCodesNotInProgram_areIgnored() {
        Result r = DegreeProgressCalculator.calculate(3.0, dataAnalytics(), set("PS101", "BU111"));
        assertEquals(0.0, r.completedCredits, DELTA);
        assertEquals(0, r.completedCourses);
    }

    @Test
    public void completedCreditsAreCappedAtRequired() {
        // Elective pool larger than the requirement: 6 courses (3.0) against a 2.0 requirement.
        Result r = DegreeProgressCalculator.calculate(2.0, dataAnalytics(),
                set("CP104", "CP164", "MA122", "ST230", "DATA200"));
        assertEquals(2.0, r.completedCredits, DELTA);
        assertEquals(0.0, r.remainingCredits, DELTA);
        assertEquals(100, r.percent);
    }

    @Test
    public void zeroRequiredCredits_fallsBackToListedCredits() {
        Result r = DegreeProgressCalculator.calculate(0.0, dataAnalytics(), set("CP104"));
        assertEquals(3.0, r.totalCredits, DELTA);
    }

    @Test
    public void nullInputs_doNotCrash() {
        Result r = DegreeProgressCalculator.calculate(3.0, null, null);
        assertEquals(0, r.totalCourses);
        assertEquals(0, r.percent);
        assertFalse(r.isComplete());
    }

    @Test
    public void formatCredits_usesOneDecimal() {
        assertEquals("1.5", DegreeProgressCalculator.formatCredits(1.5));
        assertEquals("3.0", DegreeProgressCalculator.formatCredits(3));
    }
}
