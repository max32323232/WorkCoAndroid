package cl.workco.app.view;

import android.os.Bundle;
import android.view.View;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import cl.workco.app.R;
import cl.workco.app.viewmodel.ComunidadViewModel;

public class ComunidadActivity extends BaseActivity {
    private ComunidadAdapter adapter;
    private ComunidadViewModel viewModel;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prepararPantalla(R.layout.activity_comunidad);
        viewModel = modelo(ComunidadViewModel.class);
        adapter = new ComunidadAdapter();
        RecyclerView list = findViewById(R.id.listComunidad);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        findViewById(R.id.btnVolver).setOnClickListener(v -> finish());
        viewModel.getComunidad().observe(this, datos -> {
            adapter.mostrar(datos.getProyectos(), datos.getAutores()); actualizarEstado();
        });
        viewModel.getCargando().observe(this, valor -> actualizarEstado());
        observarMensajes(viewModel);
    }

    private void actualizarEstado() {
        boolean carga = Boolean.TRUE.equals(viewModel.getCargando().getValue());
        findViewById(R.id.progress).setVisibility(carga ? View.VISIBLE : View.GONE);
        findViewById(R.id.tvVacio).setVisibility(!carga && adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
    }

    @Override protected void onStart() { super.onStart(); if (exigirSesion()) viewModel.cargar(); }
    @Override protected void onStop() { viewModel.detener(); super.onStop(); }
}
