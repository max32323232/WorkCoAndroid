package cl.workco.app.data;

import cl.workco.app.model.Usuario;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class AuthRepositorio {
    private FirebaseAuth auth;

    public AuthRepositorio() { }

    private FirebaseAuth auth() {
        if (auth == null) auth = FirebaseAuth.getInstance();
        return auth;
    }

    public Usuario usuarioActual() {
        FirebaseUser u = auth().getCurrentUser();
        return u == null ? null : new Usuario(u.getUid(), u.getEmail(), u.getDisplayName());
    }

    public void ingresar(String correo, String clave, Receptor<Usuario> receptor) {
        auth().signInWithEmailAndPassword(correo, clave).addOnCompleteListener(t -> {
            if (t.isSuccessful()) receptor.recibir(Resultado.exito(usuarioActual()));
            else receptor.recibir(Resultado.fallo(ErroresFirebase.mensaje(t.getException())));
        });
    }

    public void registrar(String correo, String clave, Receptor<Usuario> receptor) {
        auth().createUserWithEmailAndPassword(correo, clave).addOnCompleteListener(t -> {
            if (t.isSuccessful()) receptor.recibir(Resultado.exito(usuarioActual()));
            else receptor.recibir(Resultado.fallo(ErroresFirebase.mensaje(t.getException())));
        });
    }

    public void cerrarSesion() { auth().signOut(); }
}
