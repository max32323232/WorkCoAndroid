package cl.workco.app.view;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import cl.workco.app.R;
import cl.workco.app.viewmodel.ProyectoFormViewModel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class ProyectoFormActivity extends BaseActivity {
    private EditText titulo, descripcion;
    private Spinner categoria, estado, institucion;
    private ProyectoFormViewModel viewModel;
    private boolean pintando;
    private android.widget.CheckBox favorito;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prepararPantalla(R.layout.activity_proyecto_form);
        viewModel = modelo(ProyectoFormViewModel.class);
        viewModel.inicializar(getIntent().getStringExtra("proyectoId"));
        titulo = findViewById(R.id.title);
        descripcion = findViewById(R.id.description);
        categoria = findViewById(R.id.category);
        estado = findViewById(R.id.status);
        institucion = findViewById(R.id.institution);
        SelectorInstitucion.preparar(this, institucion);
        institucion.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int posicion, long id) {
                if (!pintando && Boolean.TRUE.equals(viewModel.getPuedePublicar().getValue())
                        && !Boolean.TRUE.equals(viewModel.getCargando().getValue())) {
                    viewModel.cambiarCampo("institution", SelectorInstitucion.valor(institucion));
                }
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
        favorito = findViewById(R.id.favorito);
        favorito.setOnCheckedChangeListener((b, checked) -> {
            if (!pintando) viewModel.cambiarFavorito(checked);
        });
        ((TextView) findViewById(R.id.heading))
                .setText(viewModel.esEdicion() ? R.string.edit_project : R.string.new_project);

        // Configurar las opciones antes de pintar los datos
        List<String> opcionesCat = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.categories)));
        ArrayAdapter<String> adapterCat = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, opcionesCat);
        adapterCat.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categoria.setAdapter(adapterCat);
        categoria.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (!pintando) viewModel.cambiarCampo("category", parent.getItemAtPosition(pos).toString());
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
        estado.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int posicion, long id) {
                if (!pintando) viewModel.cambiarCampo("status", parent.getItemAtPosition(posicion).toString());
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });

        // Pintar después de configurar los adaptadores
        mostrarDatos();

        escucharCampo(titulo, "title");
        escucharCampo(descripcion, "description");

        findViewById(R.id.save).setOnClickListener(v -> { if (exigirSesion()) viewModel.guardar(); });
        findViewById(R.id.cancel).setOnClickListener(v -> finish());
        findViewById(R.id.btnPerfilFormulario).setOnClickListener(v -> {
            if (exigirSesion()) startActivity(new Intent(this, PerfilActivity.class));
        });
        findViewById(R.id.btnReintentarFormulario).setOnClickListener(v -> {
            if (exigirSesion()) viewModel.cargar();
        });
        viewModel.getCargado().observe(this, valor -> { if (valor) mostrarDatos(); actualizarEstado(); });
        viewModel.getCargando().observe(this, valor -> actualizarEstado());
        viewModel.getGuardando().observe(this, valor -> actualizarEstado());
        viewModel.getPuedePublicar().observe(this, valor -> actualizarEstado());
        viewModel.getRequiereInstitucion().observe(this, valor -> actualizarEstado());
        viewModel.getErrorCarga().observe(this, valor -> actualizarEstado());
        viewModel.getMensaje().observe(this, valor -> ((TextView) findViewById(R.id.message)).setText(valor));
        viewModel.getErrores().observe(this, this::mostrarErrores);
        observarMensajes(viewModel);
        viewModel.getFinalizar().observe(this, evento -> { if (evento.consumir() != null) finish(); });
    }

    private void escucharCampo(EditText campo, String clave) {
        campo.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                if (!pintando) viewModel.cambiarCampo(clave, s.toString());
            }
        });
    }

    private void mostrarDatos() {
        pintando = true;
        titulo.setText(viewModel.getCampo("title"));
        descripcion.setText(viewModel.getCampo("description"));
        SelectorInstitucion.seleccionar(institucion, viewModel.getCampo("institution"));
        favorito.setChecked(viewModel.getFavorito());

        ArrayAdapter<String> adapterCat = (ArrayAdapter<String>) categoria.getAdapter();
        if (adapterCat != null) {
            String catActual = viewModel.getCampo("category");
            // Categoría legacy (texto libre de antes) que no esté en la lista → se inyecta antes de "Otros"
            if (catActual != null && !catActual.isEmpty() && adapterCat.getPosition(catActual) < 0) {
                int otrosIdx = adapterCat.getPosition("Otros");
                List<String> lista = new ArrayList<>();
                for (int i = 0; i < adapterCat.getCount(); i++) lista.add(adapterCat.getItem(i));
                if (otrosIdx >= 0) lista.add(otrosIdx, catActual); else lista.add(catActual);
                adapterCat.clear();
                adapterCat.addAll(lista);
                adapterCat.notifyDataSetChanged();
            }
            int posCat = adapterCat.getPosition(catActual);
            if (posCat >= 0) categoria.setSelection(posCat);
        }

        String[] estados = getResources().getStringArray(R.array.states);
        for (int i = 0; i < estados.length; i++)
            if (estados[i].equals(viewModel.getCampo("status"))) estado.setSelection(i);

        pintando = false;
    }

    private void mostrarErrores(Map<String, String> errores) {
        titulo.setError(errores.get("title"));
        descripcion.setError(errores.get("description"));
        if (errores.containsKey("category")) avisar(errores.get("category"));
        if (errores.containsKey("institution")) avisar(errores.get("institution"));
        if (errores.containsKey("title")) titulo.requestFocus();
        else if (errores.containsKey("description")) descripcion.requestFocus();
        else if (errores.containsKey("status")) avisar(errores.get("status"));
    }

    private void actualizarEstado() {
        boolean cargado = Boolean.TRUE.equals(viewModel.getCargado().getValue());
        boolean guardando = Boolean.TRUE.equals(viewModel.getGuardando().getValue());
        boolean ocupado = guardando || Boolean.TRUE.equals(viewModel.getCargando().getValue());
        findViewById(R.id.progress).setVisibility(ocupado ? View.VISIBLE : View.GONE);
        boolean puedePublicar = Boolean.TRUE.equals(viewModel.getPuedePublicar().getValue());
        findViewById(R.id.save).setEnabled(!ocupado && cargado && puedePublicar);
        findViewById(R.id.cancel).setEnabled(!guardando);
        titulo.setEnabled(!ocupado && cargado);
        descripcion.setEnabled(!ocupado && cargado);
        categoria.setEnabled(!ocupado && cargado);
        estado.setEnabled(!ocupado && cargado);
        institucion.setEnabled(!ocupado && cargado && puedePublicar);
        favorito.setEnabled(!ocupado && cargado);
        findViewById(R.id.btnPerfilFormulario).setVisibility(
                Boolean.TRUE.equals(viewModel.getRequiereInstitucion().getValue()) ? View.VISIBLE : View.GONE);
        findViewById(R.id.btnReintentarFormulario).setVisibility(
                Boolean.TRUE.equals(viewModel.getErrorCarga().getValue()) ? View.VISIBLE : View.GONE);
    }

    @Override protected void onStart() { super.onStart(); if (exigirSesion()) viewModel.cargar(); }
}
