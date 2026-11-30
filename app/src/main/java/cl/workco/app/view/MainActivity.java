package cl.workco.app.view;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import cl.workco.app.R;
import cl.workco.app.model.Proyecto;
import cl.workco.app.model.Usuario;
import cl.workco.app.viewmodel.ProyectosViewModel;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class MainActivity extends BaseActivity implements ProyectoAdapter.Acciones {
    private ProyectoAdapter adapter;
    private ProyectosViewModel viewModel;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prepararPantalla(R.layout.activity_main);
        viewModel = modelo(ProyectosViewModel.class);
        adapter = new ProyectoAdapter(this);
        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        findViewById(R.id.add).setOnClickListener(v -> abrir(ProyectoFormActivity.class));
        findViewById(R.id.btnPerfil).setOnClickListener(v ->
                startActivity(new Intent(this, PerfilActivity.class)));
        findViewById(R.id.retry).setOnClickListener(v -> { if (exigirSesion()) viewModel.iniciar(); });

        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setSelectedItemId(R.id.nav_proyectos);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_comunidad) {
                finish(); // vuelve a ComunidadActivity
                return true;
            }
            return id == R.id.nav_proyectos;
        });

        viewModel.getProyectos().observe(this, proyectos -> { adapter.mostrar(proyectos); actualizarEstado(); });
        viewModel.getCargando().observe(this, valor -> actualizarEstado());
        viewModel.getEliminando().observe(this, valor -> actualizarEstado());
        viewModel.getError().observe(this, valor -> actualizarEstado());
        viewModel.getSincronizacion().observe(this, valor -> actualizarEstado());
        observarMensajes(viewModel);
    }

    @Override protected void onStart() {
        super.onStart();
        if (!exigirSesion()) return;
        Usuario u = sesion.getUsuario();
        // Legacy: sin displayName => cae a prefijo del correo vía nombreParaMostrar
        ((TextView) findViewById(R.id.userName)).setText(u.nombreParaMostrar(null));
        viewModel.iniciar();
    }

    private void actualizarEstado() {
        boolean carga = Boolean.TRUE.equals(viewModel.getCargando().getValue());
        boolean elimina = Boolean.TRUE.equals(viewModel.getEliminando().getValue());
        boolean error = Boolean.TRUE.equals(viewModel.getError().getValue());
        findViewById(R.id.progress).setVisibility(carga || elimina ? View.VISIBLE : View.GONE);
        findViewById(R.id.retry).setVisibility(error ? View.VISIBLE : View.GONE);
        findViewById(R.id.empty).setVisibility(!carga && !error && adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.syncState)).setText(elimina
                ? "Eliminando. Si se corta internet, espera a reconectar." : viewModel.getSincronizacion().getValue());
    }

    private void abrir(Class<?> pantalla) {
        if (exigirSesion()) startActivity(new Intent(this, pantalla));
    }

    @Override public void editar(Proyecto p) {
        if (exigirSesion()) startActivity(new Intent(this, ProyectoFormActivity.class).putExtra("proyectoId", p.getId()));
    }

    @Override public void eliminar(Proyecto p) {
        if (Boolean.TRUE.equals(viewModel.getEliminando().getValue())) return;
        new MaterialAlertDialogBuilder(this).setTitle("Eliminar proyecto")
                .setMessage("¿Eliminar «" + p.getTitulo() + "»? Esta acción no se puede deshacer.")
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    if (exigirSesion()) viewModel.eliminar(p);
                }).show();
    }

    @Override public void favorito(Proyecto p) {
        if (exigirSesion()) viewModel.alternarFavorito(p);
    }

    @Override protected void onStop() { viewModel.detener(); super.onStop(); }
}