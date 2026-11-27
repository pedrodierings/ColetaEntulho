package com.example.coletaentulho;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter do calendário mensal em português fiel ao protótipo (Disponível, Selecionado, Lotado/Passado).
 */
public class CalendarDayAdapter extends RecyclerView.Adapter<CalendarDayAdapter.DayViewHolder> {

    public static class DayItem {
        public final int dayNumber;       // 0 = célula vazia de alinhamento
        public final String dateIso;      // yyyy-MM-dd
        public final boolean isDisabled;  // passado ou lotado
        public final boolean isSelected;

        public DayItem(int dayNumber, String dateIso, boolean isDisabled, boolean isSelected) {
            this.dayNumber = dayNumber;
            this.dateIso = dateIso;
            this.isDisabled = isDisabled;
            this.isSelected = isSelected;
        }
    }

    public interface OnDayClickListener {
        void onDayClick(String dateIso);
    }

    private final List<DayItem> items = new ArrayList<>();
    private final OnDayClickListener listener;

    public CalendarDayAdapter(OnDayClickListener listener) {
        this.listener = listener;
    }

    public void setDays(List<DayItem> days) {
        items.clear();
        if (days != null) {
            items.addAll(days);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DayViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_calendar_day, parent, false);
        return new DayViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DayViewHolder holder, int position) {
        DayItem item = items.get(position);
        TextView tv = holder.tvDay;

        if (item.dayNumber <= 0) {
            tv.setText("");
            tv.setBackground(null);
            tv.setOnClickListener(null);
            tv.setClickable(false);
            tv.setPaintFlags(tv.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            return;
        }

        tv.setText(String.valueOf(item.dayNumber));

        if (item.isSelected) {
            tv.setBackgroundResource(R.drawable.bg_day_selected);
            tv.setTextColor(ContextCompat.getColor(tv.getContext(), R.color.white));
            tv.setPaintFlags(tv.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            tv.setClickable(true);
            tv.setEnabled(true);
            tv.setOnClickListener(v -> listener.onDayClick(item.dateIso));
        } else if (item.isDisabled) {
            tv.setBackgroundResource(R.drawable.bg_day_disabled);
            tv.setTextColor(ContextCompat.getColor(tv.getContext(), R.color.calendar_disabled_text));
            tv.setPaintFlags(tv.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            tv.setClickable(false);
            tv.setEnabled(false);
            tv.setOnClickListener(null);
        } else {
            tv.setBackgroundResource(R.drawable.bg_day_available);
            tv.setTextColor(ContextCompat.getColor(tv.getContext(), R.color.primary));
            tv.setPaintFlags(tv.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            tv.setClickable(true);
            tv.setEnabled(true);
            tv.setOnClickListener(v -> listener.onDayClick(item.dateIso));
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class DayViewHolder extends RecyclerView.ViewHolder {
        final TextView tvDay;

        DayViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDay = itemView.findViewById(R.id.tvCalendarDay);
        }
    }
}
