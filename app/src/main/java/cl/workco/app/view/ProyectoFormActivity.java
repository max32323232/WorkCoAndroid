package cl.workco.app.view;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import cl.workco.app.R;
import cl.workco.app.viewmodel.ProyectoFormViewModel;
import java.util.Map;

public class ProyectoFormActivity extends BaseActivity {
    private EditText titulo, descripcion, categoria;
    private Spinner estado;
    private ProyectoFormViewModel viewModel;
    private boolean pintando;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prepararPantalla(R.layout.activity_proyecto_form);
        viewModel = modelo(ProyectoFormViewModel.class);
        viewModel.inicializar(getIntent().getStringExtra("proyectoId"));
        titulo = findViewById(R.id.title);
        descripcion = findViewById(R.id.description);
        categoria = findViewById(R.id.category);
        estado = findViewById(R.id.status);
        ((TextView) findViewById(R.id.heading)).setText(viewModel.esEdicion() ? R.string.edit_project : R.string.new_project);
        mostrarDatos();
        escucharCampo(titulo, "title");
        escucharCampo(descripcion, "description");
        escucharCampo(categoria, "category");
        estado.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int posicion, long id) {
                if (!pintando) viewModel.cambiarCampo("status", parent.getItemAtPosition(posicion).toString());
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
        findViewById(R.id.save).setOnClickListener(v -> { if (exigirSesion()) viewModel.guardar(); });
        findViewById(R.id.cancel).setOnClickListener(v -> finish());
        viewModel.getCargado().observe(this, valor -> { if (valor) mostrarDatos(); actualizarEstado(); });
        viewModel.getCargando().observe(this, valor -> actualizarEstado());
        viewModel.getGuardando().observe(this, valor -> actualizarEstado());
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
        categoria.setText(viewModel.getCampo("category"));
        String[] estados = getResources().getStringArray(R.array.states);
        for (int i = 0; i < estados.length; i++) if (estados[i].equals(viewModel.getCampo("status"))) estado.setSelection(i);
        pintando = false;
    }

    private void mostrarErrores(Map<String, String> errores) {
        titulo.setError(errores.get("title")); descripcion.setError(errores.get("description"));
        categoria.setError(errores.get("category"));
        if (errores.containsKey("title")) titulo.requestFocus();
        else if (errores.containsKey("description")) descripcion.requestFocus();
        else if (errores.containsKey("category")) categoria.requestFocus();
        else if (errores.containsKey("status")) avisar(errores.get("status"));
    }

    private void actualizarEstado() {
        boolean cargado = Boolean.TRUE.equals(viewModel.getCargado().getValue());
        boolean guardando = Boolean.TRUE.equals(viewModel.getGuardando().getValue());
        boolean ocupado = guardando || Boolean.TRUE.equals(viewModel.getCargando().getValue());
        findViewById(R.id.progress).setVisibility(ocupado ? View.VISIBLE : View.GONE);
        findViewById(R.id.save).setEnabled(!ocupado && cargado);
        findViewById(R.id.cancel).setEnabled(!guardando);
        titulo.setEnabled(!ocupado && cargado); descripcion.setEnabled(!ocupado && cargado);
        categoria.setEnabled(!ocupado && cargado); estado.setEnabled(!ocupado && cargado);
    }

    @Override protected void onStart() { super.onStart(); if (exigirSesion()) viewModel.cargar(); }
}
