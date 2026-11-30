package com.example.laurierpathway.ui.detail;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.laurierpathway.PathwaysApp;
import com.example.laurierpathway.R;
import com.example.laurierpathway.controller.DegreeProgressCalculator;
import com.example.laurierpathway.data.model.Course;
import com.example.laurierpathway.data.model.Program;
import com.example.laurierpathway.data.model.ProgramWithDetails;
import com.example.laurierpathway.data.repository.DataCallback;
import com.example.laurierpathway.data.repository.PathwaysRepository;
import com.example.laurierpathway.ui.common.BottomNavHelper;
import com.example.laurierpathway.ui.common.NavContract;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/**
 * Program detail screen: header + bookmark, credit progress bar, interactive course checklist
 * (Issue #7) and career outcome cards (Issue #8).
 *
 * <p>All persisted state (completed courses, bookmark) lives in Room, so rotation simply reloads
 * it. The view count is only incremented on a fresh open ({@code savedInstanceState == null}).
 */
public class MinorDetailActivity extends AppCompatActivity {

    private static final String TAG = MinorDetailActivity.class.getSimpleName();

    private PathwaysRepository repository;
    private String programId;
    private Program program;
    private boolean isBookmarked;

    private TextView tvType;
    private TextView tvTitle;
    private TextView tvDepartment;
    private TextView tvDescription;
    private TextView tvProgressSummary;
    private TextView tvRemaining;
    private ProgressBar progressBar;
    private Button btnBookmark;
    private TextView tvCareersEmpty;
    private RecyclerView rvCareers;

    private CourseChecklistAdapter checklistAdapter;
    private CareerOutcomeAdapter careerAdapter;
    private List<Course> courses;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_minor_detail);
        BottomNavHelper.applySystemBarInsets(this);

        programId = getIntent().getStringExtra(NavContract.EXTRA_PROGRAM_ID);
        if (programId == null) {
            Log.w(TAG, "Launched without EXTRA_PROGRAM_ID");
            Toast.makeText(this, R.string.detail_error_missing_program, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        repository = PathwaysApp.getRepository(this);
        bindViews();

        checklistAdapter = new CourseChecklistAdapter(this::onCourseToggled);
        RecyclerView rvChecklist = findViewById(R.id.rv_course_checklist);
        rvChecklist.setLayoutManager(new LinearLayoutManager(this));
        rvChecklist.setNestedScrollingEnabled(false);
        rvChecklist.setAdapter(checklistAdapter);

        careerAdapter = new CareerOutcomeAdapter();
        rvCareers.setLayoutManager(new LinearLayoutManager(this));
        rvCareers.setNestedScrollingEnabled(false);
        rvCareers.setAdapter(careerAdapter);

        // Count one view per visit, not one per rotation.
        if (savedInstanceState == null) {
            repository.incrementViewCount(programId);
        }

        loadDetails();
    }

    private void bindViews() {
        tvType = findViewById(R.id.tv_detail_type);
        tvTitle = findViewById(R.id.tv_detail_title);
        tvDepartment = findViewById(R.id.tv_detail_department);
        tvDescription = findViewById(R.id.tv_detail_description);
        tvProgressSummary = findViewById(R.id.tv_detail_progress);
        tvRemaining = findViewById(R.id.tv_detail_remaining);
        progressBar = findViewById(R.id.pb_detail_progress);
        btnBookmark = findViewById(R.id.btn_detail_bookmark);
        tvCareersEmpty = findViewById(R.id.tv_detail_careers_empty);
        rvCareers = findViewById(R.id.rv_career_outcomes);

        findViewById(R.id.btn_detail_back).setOnClickListener(v -> finish());
        btnBookmark.setOnClickListener(v -> onBookmarkClicked());
    }

    private void loadDetails() {
        repository.getProgramWithDetails(programId, new DataCallback<ProgramWithDetails>() {
            @Override
            public void onSuccess(ProgramWithDetails details) {
                if (isFinishing() || isDestroyed()) return;
                if (details == null || details.program == null) {
                    showMessage(getString(R.string.detail_error_not_found));
                    return;
                }
                program = details.program;
                courses = details.courses;
                isBookmarked = details.isBookmarked;

                renderHeader();
                updateBookmarkButton();
                checklistAdapter.setData(details.courses, details.completedCourseCodes);
                renderProgress();
                renderCareers(details);
            }

            @Override
            public void onError(Exception e) {
                if (isFinishing() || isDestroyed()) return;
                Log.e(TAG, "Failed to load program " + programId, e);
                showMessage(getString(R.string.detail_error_load));
            }
        });
    }

    // ---- Rendering --------------------------------------------------------------------------

    private void renderHeader() {
        tvType.setText(getString(R.string.detail_type_credits,
                program.type == null ? "" : program.type,
                DegreeProgressCalculator.formatCredits(program.totalCreditsRequired)));
        tvTitle.setText(program.title);
        tvDepartment.setText(program.department);
        boolean hasDescription = program.description != null && !program.description.isEmpty();
        tvDescription.setText(hasDescription ? program.description : "");
        tvDescription.setVisibility(hasDescription ? View.VISIBLE : View.GONE);
    }

    private void renderProgress() {
        DegreeProgressCalculator.Result result = DegreeProgressCalculator.calculate(
                program.totalCreditsRequired, courses, checklistAdapter.getCompletedCodes());

        tvProgressSummary.setText(getString(R.string.detail_progress_summary,
                DegreeProgressCalculator.formatCredits(result.completedCredits),
                DegreeProgressCalculator.formatCredits(result.totalCredits),
                result.percent));
        progressBar.setProgress(result.percent);

        if (result.isComplete()) {
            tvRemaining.setText(R.string.detail_all_complete);
        } else {
            StringBuilder codes = new StringBuilder();
            for (Course c : result.remainingCourses) {
                if (codes.length() > 0) codes.append(", ");
                codes.append(c.courseCode);
            }
            tvRemaining.setText(getString(R.string.detail_remaining_summary,
                    DegreeProgressCalculator.formatCredits(result.remainingCredits),
                    result.remainingCourses.size(),
                    codes.toString()));
        }
    }

    private void renderCareers(ProgramWithDetails details) {
        careerAdapter.setData(details.careerOutcomes);
        boolean empty = details.careerOutcomes == null || details.careerOutcomes.isEmpty();
        tvCareersEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvCareers.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void updateBookmarkButton() {
        btnBookmark.setText(isBookmarked ? R.string.detail_bookmarked : R.string.detail_bookmark);
    }

    // ---- Interaction ------------------------------------------------------------------------

    private void onCourseToggled(Course course, boolean isCompleted) {
        // Update the UI immediately, then persist; roll back if the write fails.
        checklistAdapter.setCompleted(course.courseCode, isCompleted);
        renderProgress();

        repository.toggleCourseCompletion(course.courseCode, isCompleted, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                // Already reflected in the UI.
            }

            @Override
            public void onError(Exception e) {
                if (isFinishing() || isDestroyed()) return;
                Log.e(TAG, "Failed to save " + course.courseCode, e);
                checklistAdapter.setCompleted(course.courseCode, !isCompleted);
                renderProgress();
                showMessage(getString(R.string.detail_error_save));
            }
        });
    }

    private void onBookmarkClicked() {
        btnBookmark.setEnabled(false);
        repository.toggleBookmark(programId, new DataCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean nowBookmarked) {
                if (isFinishing() || isDestroyed()) return;
                btnBookmark.setEnabled(true);
                isBookmarked = Boolean.TRUE.equals(nowBookmarked);
                updateBookmarkButton();
                showMessage(getString(isBookmarked
                        ? R.string.detail_bookmark_added : R.string.detail_bookmark_removed));
            }

            @Override
            public void onError(Exception e) {
                if (isFinishing() || isDestroyed()) return;
                Log.e(TAG, "Failed to toggle bookmark for " + programId, e);
                btnBookmark.setEnabled(true);
                showMessage(getString(R.string.detail_error_save));
            }
        });
    }

    private void showMessage(String message) {
        Snackbar.make(findViewById(android.R.id.content), message, Snackbar.LENGTH_SHORT).show();
    }
}
