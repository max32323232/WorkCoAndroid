package cl.workco.app.view;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import cl.workco.app.R;
import cl.workco.app.viewmodel.AutenticacionViewModel;
import java.util.Map;

public abstract class AutenticacionActivity extends BaseActivity {
    private EditText nombre, email, password, confirm;
    private AutenticacionViewModel viewModel;
    private boolean navegando;

    protected abstract boolean esRegistro();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prepararPantalla(R.layout.activity_auth);
        viewModel = modelo(AutenticacionViewModel.class);
        nombre = findViewById(R.id.name);
        email = findViewById(R.id.email);
        password = findViewById(R.id.password);
        confirm = findViewById(R.id.confirm);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        if (esRegistro()) {
            ((TextView) findViewById(R.id.heading)).setText(R.string.register);
            findViewById(R.id.nameBox).setVisibility(View.VISIBLE);
            findViewById(R.id.confirmBox).setVisibility(View.VISIBLE);
            ((TextView) findViewById(R.id.submit)).setText(R.string.register);
            ((TextView) findViewById(R.id.switchScreen)).setText(R.string.to_login);
        }

        findViewById(R.id.submit).setOnClickListener(v -> {
            if (esRegistro()) {
                viewModel.registrar(
                        email.getText().toString(),
                        password.getText().toString(),
                        confirm.getText().toString(),
                        nombre.getText().toString());
            } else {
                viewModel.ingresar(email.getText().toString(), password.getText().toString());
            }
        });

        findViewById(R.id.switchScreen).setOnClickListener(v -> {
            if (esRegistro()) finish();
            else startActivity(new Intent(this, RegistroActivity.class));
        });

        viewModel.getOcupado().observe(this, valor -> {
            findViewById(R.id.progress).setVisibility(valor ? View.VISIBLE : View.GONE);
            findViewById(R.id.submit).setEnabled(!valor);
            findViewById(R.id.switchScreen).setEnabled(!valor);
            nombre.setEnabled(!valor);
            email.setEnabled(!valor);
            password.setEnabled(!valor);
            confirm.setEnabled(!valor);
        });
        viewModel.getErrores().observe(this, this::mostrarErrores);
        viewModel.getAutenticado().observe(this, valor -> { if (valor) abrirPrincipal(); });
        observarMensajes(viewModel);
    }

    private void mostrarErrores(Map<String, String> errores) {
        nombre.setError(errores.get("nombre"));
        email.setError(errores.get("email"));
        password.setError(errores.get("password"));
        confirm.setError(errores.get("confirm"));
        if (errores.containsKey("nombre")) nombre.requestFocus();
        else if (errores.containsKey("email")) email.requestFocus();
        else if (errores.containsKey("password")) password.requestFocus();
        else if (errores.containsKey("confirm")) confirm.requestFocus();
    }

    private void abrirPrincipal() {
        if (navegando) return;
        navegando = true;
        finish(); // vuelve a la Comunidad (launcher público)
    }

    @Override protected void onStart() {
        super.onStart();
        if (sesion.getUsuario() != null) abrirPrincipal();
    }
}