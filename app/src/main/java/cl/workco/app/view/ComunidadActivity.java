package cl.workco.app.view;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import cl.workco.app.R;
import cl.workco.app.model.Proyecto;
import cl.workco.app.viewmodel.ComunidadViewModel;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ComunidadActivity extends BaseActivity {
    private ComunidadAdapter adapter;
    private ComunidadViewModel viewModel;
    private List<Proyecto> todosProyectos = new ArrayList<>();
    private Map<String, String> todosAutores = new HashMap<>();
    private EditText searchInput;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prepararPantalla(R.layout.activity_comunidad);
        viewModel = modelo(ComunidadViewModel.class);
        adapter = new ComunidadAdapter();
        RecyclerView list = findViewById(R.id.listComunidad);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        searchInput = findViewById(R.id.searchInput);
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { aplicarFiltro(); }
        });

        findViewById(R.id.btnPerfil).setOnClickListener(v -> abrirPerfil());
        findViewById(R.id.btnElegirInstitucion).setOnClickListener(v -> abrirPerfil());
        findViewById(R.id.btnReintentarComunidad).setOnClickListener(v -> {
            if (exigirSesion()) viewModel.cargar();
        });

        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setSelectedItemId(R.id.nav_comunidad);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_comunidad) return true;
            if (id == R.id.nav_proyectos) {
                if (exigirSesion()) {
                    startActivity(new Intent(this, MainActivity.class));
                    return true;
                }
                return false;
            }
            return false;
        });

        viewModel.getComunidad().observe(this, datos -> {
            todosProyectos = new ArrayList<>(datos.getProyectos());
            todosAutores = new HashMap<>(datos.getAutores());
            aplicarFiltro();
        });
        viewModel.getCargando().observe(this, valor -> actualizarEstado());
        viewModel.getEstado().observe(this, valor -> actualizarEstado());
        viewModel.getRequiereInstitucion().observe(this, valor -> actualizarEstado());
        viewModel.getError().observe(this, valor -> actualizarEstado());
        viewModel.getInstitucion().observe(this, valor -> {
            ((TextView) findViewById(R.id.tvInstitucionComunidad)).setText(valor);
            findViewById(R.id.tvInstitucionComunidad).setVisibility(
                    valor == null || valor.isEmpty() ? View.GONE : View.VISIBLE);
        });
        observarMensajes(viewModel);
    }

    @Override protected void prepararPantalla(int layout) {
        // Insets solo de barras del sistema (ignoramos IME porque hay BottomNav fijo)
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(layout);
        View root = findViewById(R.id.root);
        int l = root.getPaddingLeft(), t = root.getPaddingTop();
        int r = root.getPaddingRight(), b = root.getPaddingBottom();
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            androidx.core.graphics.Insets bars =
                    insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars());
            v.setPadding(l + bars.left, t + bars.top, r + bars.right, b + bars.bottom);
            return insets;
        });
        androidx.core.view.ViewCompat.requestApplyInsets(root);
    }

    private void abrirPerfil() {
        if (exigirSesion()) {
            startActivity(new Intent(this, PerfilActivity.class));
        }
    }

    private void aplicarFiltro() {
        String query = searchInput == null ? "" : searchInput.getText().toString().trim().toLowerCase();
        List<Proyecto> filtrados = new ArrayList<>();
        Map<String, String> autoresFiltrados = new HashMap<>();
        for (Proyecto p : todosProyectos) {
            String autor = todosAutores.getOrDefault(p.getUserId(), "").toLowerCase();
            String titulo = p.getTitulo() == null ? "" : p.getTitulo().toLowerCase();
            String desc = p.getDescripcion() == null ? "" : p.getDescripcion().toLowerCase();
            String cat = p.getCategoria() == null ? "" : p.getCategoria().toLowerCase();
            if (query.isEmpty() || titulo.contains(query) || desc.contains(query)
                    || cat.contains(query) || autor.contains(query)) {
                filtrados.add(p);
                if (todosAutores.containsKey(p.getUserId())) {
                    autoresFiltrados.put(p.getUserId(), todosAutores.get(p.getUserId()));
                }
            }
        }
        adapter.mostrar(filtrados, autoresFiltrados);
        actualizarEstado();
    }

    private void actualizarEstado() {
        boolean carga = Boolean.TRUE.equals(viewModel.getCargando().getValue());
        findViewById(R.id.progress).setVisibility(carga ? View.VISIBLE : View.GONE);
        findViewById(R.id.estadoComunidad).setVisibility(
                !carga && adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
        String mensaje = viewModel.getEstado().getValue();
        ((TextView) findViewById(R.id.tvVacio)).setText(mensaje == null || mensaje.isEmpty()
                ? getString(R.string.comunidad_vacio) : mensaje);
        findViewById(R.id.btnElegirInstitucion).setVisibility(
                Boolean.TRUE.equals(viewModel.getRequiereInstitucion().getValue()) ? View.VISIBLE : View.GONE);
        findViewById(R.id.btnReintentarComunidad).setVisibility(
                Boolean.TRUE.equals(viewModel.getError().getValue()) ? View.VISIBLE : View.GONE);
    }

    @Override protected void onStart() {
        super.onStart();
        if (!exigirSesion()) return;
        ((BottomNavigationView) findViewById(R.id.bottomNav)).setSelectedItemId(R.id.nav_comunidad);
        viewModel.cargar();
    }

    @Override protected void onStop() {
        viewModel.detener();
        super.onStop();
    }
}
