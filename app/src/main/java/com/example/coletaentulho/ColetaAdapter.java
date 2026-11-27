package com.example.coletaentulho;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.coletaentulho.data.Coleta;

import java.util.ArrayList;
import java.util.List;

public class ColetaAdapter extends RecyclerView.Adapter<ColetaAdapter.ColetaViewHolder> {

    public interface OnColetaClickListener {
        void onColetaClick(Coleta coleta);
    }

    private List<Coleta> lista = new ArrayList<>();
    private final OnColetaClickListener listener;

    public ColetaAdapter(OnColetaClickListener listener) {
        this.listener = listener;
    }

    public void setLista(List<Coleta> novaLista) {
        this.lista = novaLista != null ? novaLista : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ColetaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_coleta, parent, false);
        return new ColetaViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ColetaViewHolder holder, int position) {
        Coleta item = lista.get(position);
        Context ctx = holder.itemView.getContext();

        holder.tvProtocolo.setText(item.getProtocoloFormatado());
        holder.tvStatus.setText(item.getStatus());
        holder.tvMaterial.setText(item.getTipoEntulho());
        holder.tvVolume.setText("Volume: " + item.getQuantidade());
        holder.tvEndereco.setText(item.getEnderecoCompleto());
        holder.tvData.setText(item.getDataSolicitacao());

        int corStatus = getCorStatus(ctx, item.getStatus());
        ViewCompat.setBackgroundTintList(holder.tvStatus, ColorStateList.valueOf(corStatus));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onColetaClick(item);
            }
        });
    }

    public static int getCorStatus(Context ctx, String status) {
        if (Coleta.STATUS_AGENDADA.equalsIgnoreCase(status)) {
            return ContextCompat.getColor(ctx, R.color.status_blue);
        } else if (Coleta.STATUS_REALIZADA.equalsIgnoreCase(status) || "Concluída".equalsIgnoreCase(status)) {
            return ContextCompat.getColor(ctx, R.color.status_green);
        } else if (Coleta.STATUS_CANCELADA.equalsIgnoreCase(status)) {
            return ContextCompat.getColor(ctx, R.color.status_red);
        }
        return ContextCompat.getColor(ctx, R.color.accent_orange);
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }

    static class ColetaViewHolder extends RecyclerView.ViewHolder {
        TextView tvProtocolo;
        TextView tvStatus;
        TextView tvMaterial;
        TextView tvVolume;
        TextView tvEndereco;
        TextView tvData;

        public ColetaViewHolder(@NonNull View itemView) {
            super(itemView);
            tvProtocolo = itemView.findViewById(R.id.tvProtocolo);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvMaterial = itemView.findViewById(R.id.tvMaterial);
            tvVolume = itemView.findViewById(R.id.tvVolume);
            tvEndereco = itemView.findViewById(R.id.tvEndereco);
            tvData = itemView.findViewById(R.id.tvData);
        }
    }
}
