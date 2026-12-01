package cl.workco.app.view;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import cl.workco.app.R;
import cl.workco.app.model.Proyecto;
import cl.workco.app.viewmodel.PerfilViewModel;
import cl.workco.app.viewmodel.ProyectosViewModel;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.List;
import java.util.ArrayList;
import android.text.InputFilter;
import android.text.InputType;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import com.google.android.material.button.MaterialButtonToggleGroup;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import java.util.Arrays;


public class PerfilActivity extends BaseActivity implements ProyectoAdapter.Acciones {
    private EditText descripcion, habilidad;
    private Spinner spInstitucion;
    private ChipGroup chips;
    private ProyectoAdapter adapter;
    private PerfilViewModel perfil;
    private ProyectosViewModel proyectos;
    private boolean pintando;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);

        prepararPantalla(R.layout.activity_perfil);

        MaterialButtonToggleGroup temas = findViewById(R.id.grupoTema);
        int modo = Apariencia.modoGuardado(this);
        int seleccionado = modo == AppCompatDelegate.MODE_NIGHT_YES ? R.id.temaOscuro
                : modo == AppCompatDelegate.MODE_NIGHT_NO ? R.id.temaClaro : R.id.temaSistema;
        temas.check(seleccionado);
        temas.addOnButtonCheckedListener((grupo, id, marcado) -> {
            if (!marcado) return;
            int elegido = id == R.id.temaOscuro ? AppCompatDelegate.MODE_NIGHT_YES
                    : id == R.id.temaClaro ? AppCompatDelegate.MODE_NIGHT_NO
                    : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
            Apariencia.guardar(this, elegido);
        });

        perfil = modelo(PerfilViewModel.class);

        spInstitucion = findViewById(R.id.spInstitucion);

        ArrayAdapter<String> institucionesAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                new ArrayList<>(Arrays.asList(
                        getResources().getStringArray(
                                R.array.instituciones_educativas))));

        institucionesAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        spInstitucion.setAdapter(institucionesAdapter);

        findViewById(R.id.btnGuardarInstitucion).setOnClickListener(v -> {
            if (!exigirSesion()) return;

            if (spInstitucion.getSelectedItemPosition() <= 0) {
                avisar("Selecciona tu institución educativa.");
                return;
            }

            perfil.guardarInstitucion(
                    spInstitucion.getSelectedItem().toString());
        });

        perfil.getInstitucion().observe(this, valor -> {
            int posicion = 0;

            if (valor != null && !valor.isEmpty()) {
                posicion = institucionesAdapter.getPosition(valor);

                if (posicion < 0) {
                    institucionesAdapter.add(valor);
                    posicion = institucionesAdapter.getPosition(valor);
                }
            }

            spInstitucion.setSelection(Math.max(posicion, 0));
        });

        perfil.getCambiandoInstitucion().observe(
                this,
                valor -> actualizarEdicion());

        findViewById(R.id.btnEditarNombre)
                .setOnClickListener(v -> mostrarEditorNombre());

        proyectos = modelo(ProyectosViewModel.class);

        descripcion = findViewById(R.id.etDescripcion);

        habilidad = findViewById(R.id.etHabilidad);

        chips = findViewById(R.id.chipsHabilidades);

        adapter = new ProyectoAdapter(this);

        RecyclerView lista = findViewById(R.id.listaProyectos);

        lista.setLayoutManager(new LinearLayoutManager(this));

        lista.setAdapter(adapter);

        descripcion.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override
            public void afterTextChanged(Editable s) {
                if (!pintando) perfil.cambiarDescripcion(s.toString()); }
        });

        descripcion.setOnFocusChangeListener((v, foco) -> { if (!foco) perfil.guardarDescripcion(); });

        findViewById(R.id.btnAgregarHabilidad).setOnClickListener(v -> agregarHabilidad());
        habilidad.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_DONE) { agregarHabilidad(); return true; }
            return false;
        });

        findViewById(R.id.btnVolver).setOnClickListener(v -> finish());

        perfil.getNombre().observe(this, valor -> ((TextView) findViewById(R.id.tvNombre)).setText(valor));

        perfil.getCambiandoNombre().observe(
                this,
                valor -> actualizarEdicion());

        perfil.getEstadoGuardado().observe(this, valor -> ((TextView) findViewById(R.id.tvEstadoGuardado)).setText(valor));

        perfil.getDescripcion().observe(this, valor -> {
            if (valor.equals(descripcion.getText().toString())) return;
            pintando = true;
            descripcion.setText(valor);
            pintando = false;
        });

        findViewById(R.id.btnCerrarSesion).setOnClickListener(v -> {
            perfil.detener();
            proyectos.detener();
            sesion.cerrarSesion();
            navegar(LoginActivity.class);
        });

        perfil.getHabilidades().observe(this, this::mostrarHabilidades);

        perfil.getErrorHabilidad().observe(this, valor -> habilidad.setError(valor));

        perfil.getHabilidadAgregada().observe(this, evento -> {
            if (evento.consumir() != null) habilidad.setText("");
        });

        perfil.getCargado().observe(this, valor -> actualizarEdicion());

        perfil.getCambiandoHabilidad().observe(this, valor -> actualizarEdicion());

        proyectos.getProyectos().observe(this, datos -> {
            List<Proyecto> favoritos = new ArrayList<>();
            for (Proyecto p : datos) if (p.isFavorito()) favoritos.add(p);
            adapter.mostrar(favoritos);
            findViewById(R.id.tvSinProyectos).setVisibility(favoritos.isEmpty() ? View.VISIBLE : View.GONE);
        });

        proyectos.getError().observe(this, error -> {
            if (error) {
                findViewById(R.id.tvSinProyectos).setVisibility(View.GONE);
                avisar(proyectos.getSincronizacion().getValue());
            }
        });

        observarMensajes(perfil);

        observarMensajes(proyectos);
    }

    private void agregarHabilidad() { if (exigirSesion()) perfil.agregarHabilidad(habilidad.getText().toString()); }

    private void actualizarEdicion() {
        boolean guardandoInstitucion = Boolean.TRUE.equals(
                perfil.getCambiandoInstitucion().getValue());
        boolean permiteInstitucion = Boolean.TRUE.equals(
                perfil.getCargado().getValue()) && !guardandoInstitucion;
        boolean cargado =
                Boolean.TRUE.equals(perfil.getCargado().getValue());
        boolean ocupado =
                Boolean.TRUE.equals(perfil.getCambiandoHabilidad().getValue());
        boolean guardandoNombre =
                Boolean.TRUE.equals(perfil.getCambiandoNombre().getValue());

        spInstitucion.setEnabled(permiteInstitucion);

        findViewById(R.id.btnGuardarInstitucion)
                .setEnabled(permiteInstitucion);

        descripcion.setEnabled(cargado);

        habilidad.setEnabled(cargado && !ocupado);

        findViewById(R.id.btnAgregarHabilidad).setEnabled(
                cargado && !ocupado);

        findViewById(R.id.btnEditarNombre).setEnabled(
                Boolean.TRUE.equals(perfil.getCargado().getValue())
                        && !guardandoNombre);
    }

    private void mostrarEditorNombre() {
        if (!exigirSesion()) return;

        EditText entrada = new EditText(this);

        entrada.setHint("Nombre del perfil");
        entrada.setSingleLine(true);
        entrada.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_FLAG_CAP_WORDS);

        entrada.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(80)
        });

        String actual = perfil.getNombre().getValue();
        entrada.setText(actual == null ? "" : actual);
        entrada.setSelection(entrada.getText().length());

        AlertDialog dialogo = new MaterialAlertDialogBuilder(this)
                .setTitle("Editar nombre")
                .setView(entrada)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton("Guardar", null)
                .create();

        dialogo.show();

        dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String nuevoNombre =
                            entrada.getText().toString().trim();

                    if (nuevoNombre.isEmpty()) {
                        entrada.setError("Ingresa un nombre");
                        entrada.requestFocus();
                        return;
                    }

                    if (!exigirSesion()) {
                        dialogo.dismiss();
                        return;
                    }

                    perfil.guardarNombre(nuevoNombre);
                    dialogo.dismiss();
                });
    }

    private void mostrarHabilidades(List<String> habilidades) {
        chips.removeAllViews();
        for (String h : habilidades) {
            Chip chip = new Chip(this);
            chip.setText(h);
            chip.setCloseIconVisible(true);
            chip.setCloseIconContentDescription(getString(R.string.perfil_quitar_habilidad, h));
            chip.setOnCloseIconClickListener(v -> { if (exigirSesion()) perfil.quitarHabilidad(h); });
            chips.addView(chip);
        }
        findViewById(R.id.tvSinHabilidades).setVisibility(habilidades.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!exigirSesion()) return;
        perfil.iniciar(); proyectos.iniciar();
    }

    @Override
    protected void onStop() { perfil.detener(); proyectos.detener(); super.onStop(); }

    @Override
    public void editar(Proyecto p) {
        if (exigirSesion()) startActivity(new Intent(this, ProyectoFormActivity.class).putExtra("proyectoId", p.getId()));
    }

    @Override
    public void eliminar(Proyecto p) {
        if (Boolean.TRUE.equals(proyectos.getEliminando().getValue())) return;
        new MaterialAlertDialogBuilder(this).setTitle(R.string.perfil_eliminar_titulo)
                .setMessage(getString(R.string.perfil_eliminar_mensaje, p.getTitulo()))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    if (exigirSesion()) proyectos.eliminar(p);
                }).show();
    }

    @Override
    public void favorito(Proyecto p) {
        if (exigirSesion()) proyectos.alternarFavorito(p);
    }
}
