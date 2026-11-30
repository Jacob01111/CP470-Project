package com.example.laurierpathway.ui.detail;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.laurierpathway.R;
import com.example.laurierpathway.controller.DegreeProgressCalculator;
import com.example.laurierpathway.data.model.Course;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Interactive course checklist for {@link MinorDetailActivity} (Issue #7). */
public class CourseChecklistAdapter extends RecyclerView.Adapter<CourseChecklistAdapter.ViewHolder> {

    public interface OnCourseToggledListener {
        void onCourseToggled(Course course, boolean isCompleted);
    }

    private final List<Course> courses = new ArrayList<>();
    private final Set<String> completed = new HashSet<>();
    private final OnCourseToggledListener listener;

    public CourseChecklistAdapter(OnCourseToggledListener listener) {
        this.listener = listener;
    }

    public void setData(List<Course> newCourses, Set<String> completedCodes) {
        courses.clear();
        if (newCourses != null) courses.addAll(newCourses);
        completed.clear();
        if (completedCodes != null) completed.addAll(completedCodes);
        notifyDataSetChanged();
    }

    /** Local, immediate state change; the Activity persists it through the repository. */
    public void setCompleted(String courseCode, boolean isCompleted) {
        if (isCompleted) completed.add(courseCode); else completed.remove(courseCode);
        notifyDataSetChanged();
    }

    public Set<String> getCompletedCodes() {
        return new HashSet<>(completed);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_course_checklist, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final Course course = courses.get(position);
        holder.title.setText(course.courseCode + "  " + course.title);
        holder.credits.setText(holder.itemView.getContext().getString(
                R.string.detail_course_credits, DegreeProgressCalculator.formatCredits(course.credits)));

        // Detach before setChecked so recycled rows don't fire a stale toggle.
        holder.checkBox.setOnCheckedChangeListener(null);
        holder.checkBox.setChecked(completed.contains(course.courseCode));
        holder.checkBox.setOnCheckedChangeListener((button, isChecked) -> {
            if (listener != null) listener.onCourseToggled(course, isChecked);
        });
        holder.itemView.setOnClickListener(v -> holder.checkBox.toggle());
    }

    @Override
    public int getItemCount() {
        return courses.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final CheckBox checkBox;
        final TextView title;
        final TextView credits;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            checkBox = itemView.findViewById(R.id.cb_course_done);
            title = itemView.findViewById(R.id.tv_course_title);
            credits = itemView.findViewById(R.id.tv_course_credits);
        }
    }
}
