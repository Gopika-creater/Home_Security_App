package com.example.securityapp;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.FirebaseApp;
import com.google.firebase.database.*;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

public class LogFragment extends Fragment {

    RecyclerView recyclerView;
    LogAdapter adapter;

    ArrayList<LogItem> logList = new ArrayList<>();
    ArrayList<LogItem> fullLogList = new ArrayList<>(); // master list

    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_log, container, false);

        recyclerView = view.findViewById(R.id.logRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        Toolbar toolbar = view.findViewById(R.id.toolbar);
        toolbar.setTitle("Security Logs");

        FloatingActionButton fab = view.findViewById(R.id.fab);
        fab.setOnClickListener(v -> showFilterDialog());

        adapter = new LogAdapter(logList);
        recyclerView.setAdapter(adapter);

        fetchLogs();

        return view;
    }

    private void fetchLogs() {

        FirebaseApp dbApp = FirebaseApp.getInstance("DatabaseProject");
        DatabaseReference logsRef = FirebaseDatabase.getInstance(dbApp).getReference("logs");

        logsRef.addValueEventListener(new ValueEventListener() {

            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                fullLogList.clear();

                for (DataSnapshot child : snapshot.getChildren()) {

                    String event = child.child("event").getValue(String.class);
                    String result = child.child("result").getValue(String.class);
                    Long timestamp = child.child("timestamp").getValue(Long.class);

                    if (event != null && result != null && timestamp != null) {

                        String name = result.replace("Approved: ", "")
                                .replace("Manual rejection by user", "Unknown");

                        String decision = result.contains("Approved") ? "Approved" : "Denied";

                        String time = sdf.format(new Date(timestamp));

                        fullLogList.add(new LogItem(name, decision, time));
                    }
                }

                showAllLogs();
            }


            @Override
            public void onCancelled(@NonNull DatabaseError error) { }
        });
    }

    // Show all logs (default)
    private void showAllLogs() {
        logList.clear();
        logList.addAll(fullLogList);
        Collections.reverse(logList);
        adapter.notifyDataSetChanged();
    }

    // ================= FILTER DIALOG =================

    private void showFilterDialog() {

        Dialog dialog = new Dialog(getContext());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.bottomfilterlayout); // put xml name

        LinearLayout today = dialog.findViewById(R.id.filter_today);
        LinearLayout yesterday = dialog.findViewById(R.id.filter_yesterday);
        LinearLayout week = dialog.findViewById(R.id.filter_week);
        LinearLayout back = dialog.findViewById(R.id.go_back);

        today.setOnClickListener(v -> {
            dialog.dismiss();
            filterToday();
        });

        yesterday.setOnClickListener(v -> {
            dialog.dismiss();
            filterYesterday();
        });

        week.setOnClickListener(v -> {
            dialog.dismiss();
            filterWeek();
        });

        back.setOnClickListener(v -> {
            dialog.dismiss();
            ((MainActivity) getActivity()).replaceFragment(new HomeFragment());
        });

        dialog.show();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setGravity(Gravity.BOTTOM);
        }
    }

    // ================= FILTER LOGIC =================

    private void filterToday() {
        filterByDays(0);
    }

    private void filterYesterday() {
        filterByDays(1);
    }

    private void filterWeek() {
        filterByDays(7);
    }

    private void filterByDays(int daysBack) {

        logList.clear();

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -daysBack);
        Date targetDate = cal.getTime();

        for (LogItem item : fullLogList) {
            try {
                Date logDate = sdf.parse(item.time);

                if (logDate != null && isSameDay(logDate, targetDate, daysBack)) {
                    logList.add(item);
                }

            } catch (ParseException e) {
                e.printStackTrace();
            }
        }

        Collections.reverse(logList);
        adapter.notifyDataSetChanged();
    }

    private boolean isSameDay(Date logDate, Date targetDate, int mode) {

        Calendar logCal = Calendar.getInstance();
        Calendar targetCal = Calendar.getInstance();

        logCal.setTime(logDate);
        targetCal.setTime(targetDate);

        if (mode == 7) {
            targetCal.add(Calendar.DAY_OF_YEAR, -7);
            return logCal.after(targetCal);
        }

        return logCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
                logCal.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR);
    }
}
