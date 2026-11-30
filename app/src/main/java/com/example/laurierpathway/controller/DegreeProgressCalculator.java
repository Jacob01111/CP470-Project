package com.example.laurierpathway.controller;

import com.example.laurierpathway.data.model.Course;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Pure-Java credit and remaining-course math for one program's checklist (Issue #7).
 *
 * <p>No Android imports, so it is unit-testable with plain JUnit. Because completion is stored
 * per course code (not per program), the same {@code completedCodes} set can be passed for every
 * program and a shared course such as CP104 is credited everywhere automatically.
 */
public final class DegreeProgressCalculator {

    private DegreeProgressCalculator() {}

    /** Immutable result of one calculation. */
    public static final class Result {
        public final double totalCredits;
        public final double completedCredits;
        public final double remainingCredits;
        public final int totalCourses;
        public final int completedCourses;
        public final int percent;                      // 0-100
        public final List<Course> remainingCourses;    // in checklist order

        Result(double totalCredits, double completedCredits, int totalCourses,
               int completedCourses, List<Course> remainingCourses) {
            this.totalCredits = totalCredits;
            this.completedCredits = completedCredits;
            this.remainingCredits = Math.max(0.0, totalCredits - completedCredits);
            this.totalCourses = totalCourses;
            this.completedCourses = completedCourses;
            this.remainingCourses = Collections.unmodifiableList(remainingCourses);
            this.percent = totalCredits <= 0
                    ? 0
                    : (int) Math.round(Math.min(1.0, completedCredits / totalCredits) * 100.0);
        }

        public boolean isComplete() {
            return totalCourses > 0 && remainingCourses.isEmpty();
        }
    }

    /**
     * @param totalCreditsRequired the program's required credits; if {@code <= 0} the sum of the
     *                             listed course credits is used instead
     * @param courses              the program's courses (may be null/empty)
     * @param completedCodes       course codes the student has completed (may be null)
     */
    public static Result calculate(double totalCreditsRequired, List<Course> courses,
                                   Set<String> completedCodes) {
        List<Course> safeCourses = courses != null ? courses : Collections.<Course>emptyList();

        double listedCredits = 0.0;
        double completedCredits = 0.0;
        int completedCount = 0;
        List<Course> remaining = new ArrayList<>();

        for (Course c : safeCourses) {
            listedCredits += c.credits;
            if (completedCodes != null && completedCodes.contains(c.courseCode)) {
                completedCredits += c.credits;
                completedCount++;
            } else {
                remaining.add(c);
            }
        }

        double total = totalCreditsRequired > 0 ? totalCreditsRequired : listedCredits;
        // A program can list more elective credit than it requires; never report > 100%.
        completedCredits = Math.min(completedCredits, total);

        return new Result(total, completedCredits, safeCourses.size(), completedCount, remaining);
    }

    /** "1.5", "3.0" - one decimal place, locale-independent. */
    public static String formatCredits(double credits) {
        return String.format(Locale.US, "%.1f", credits);
    }
}
