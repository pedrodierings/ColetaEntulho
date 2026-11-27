package com.example.coletaentulho;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.coletaentulho.data.Coleta;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class AgendaEmpresaAdapter extends RecyclerView.Adapter<AgendaEmpresaAdapter.AgendaViewHolder> {

    public interface OnAcaoStatusListener {
        void onAlterarStatus(Coleta coleta, String novoStatus);
    }

    private List<Coleta> lista = new ArrayList<>();
    private final OnAcaoStatusListener listener;

    public AgendaEmpresaAdapter(OnAcaoStatusListener listener) {
        this.listener = listener;
    }

    public void setLista(List<Coleta> novaLista) {
        this.lista = novaLista != null ? novaLista : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AgendaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_agenda_empresa, parent, false);
        return new AgendaViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AgendaViewHolder holder, int position) {
        Coleta item = lista.get(position);
        Context ctx = holder.itemView.getContext();

        holder.tvAgendaHorario.setText(item.getHorario());
        holder.tvAgendaBairro.setText(item.getBairro());
        holder.tvAgendaStatus.setText(item.getStatus());
        holder.tvAgendaEndereco.setText(item.getEndereco());
        holder.tvAgendaSolicitante.setText(item.getNome() + " • " + item.getTelefone());
        holder.tvAgendaMaterial.setText(item.getTipoEntulho() + " • " + item.getQuantidade());

        int corStatus = ColetaAdapter.getCorStatus(ctx, item.getStatus());
        ViewCompat.setBackgroundTintList(holder.tvAgendaStatus, ColorStateList.valueOf(corStatus));

        String status = item.getStatus();
        if (Coleta.STATUS_REALIZADA.equalsIgnoreCase(status) || Coleta.STATUS_CANCELADA.equalsIgnoreCase(status)) {
            holder.layoutAcoesEmpresa.setVisibility(View.GONE);
        } else {
            holder.layoutAcoesEmpresa.setVisibility(View.VISIBLE);
            if (Coleta.STATUS_AGENDADA.equalsIgnoreCase(status)) {
                holder.btnAgendaAvancar.setText("Marcar realizada");
                holder.btnAgendaAvancar.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onAlterarStatus(item, Coleta.STATUS_REALIZADA);
                    }
                });
            } else {
                holder.btnAgendaAvancar.setText("Confirmar rota");
                holder.btnAgendaAvancar.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onAlterarStatus(item, Coleta.STATUS_AGENDADA);
                    }
                });
            }

            holder.btnAgendaCancelar.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onAlterarStatus(item, Coleta.STATUS_CANCELADA);
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }

    static class AgendaViewHolder extends RecyclerView.ViewHolder {
        TextView tvAgendaHorario;
        TextView tvAgendaBairro;
        TextView tvAgendaStatus;
        TextView tvAgendaEndereco;
        TextView tvAgendaSolicitante;
        TextView tvAgendaMaterial;
        LinearLayout layoutAcoesEmpresa;
        MaterialButton btnAgendaCancelar;
        MaterialButton btnAgendaAvancar;

        public AgendaViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAgendaHorario = itemView.findViewById(R.id.tvAgendaHorario);
            tvAgendaBairro = itemView.findViewById(R.id.tvAgendaBairro);
            tvAgendaStatus = itemView.findViewById(R.id.tvAgendaStatus);
            tvAgendaEndereco = itemView.findViewById(R.id.tvAgendaEndereco);
            tvAgendaSolicitante = itemView.findViewById(R.id.tvAgendaSolicitante);
            tvAgendaMaterial = itemView.findViewById(R.id.tvAgendaMaterial);
            layoutAcoesEmpresa = itemView.findViewById(R.id.layoutAcoesEmpresa);
            btnAgendaCancelar = itemView.findViewById(R.id.btnAgendaCancelar);
            btnAgendaAvancar = itemView.findViewById(R.id.btnAgendaAvancar);
        }
    }
}
