package cl.workco.app.data;

import cl.workco.app.model.Perfil;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.Source;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PerfilRepositorio {
    public static final String COLLECTION_NAME = "usuarios";
    private FirebaseFirestore db;

    private FirebaseFirestore db() {
        if (db == null) db = FirebaseFirestore.getInstance();
        return db;
    }

    private Perfil convertir(DocumentSnapshot snap) {
        List<String> habilidades = new ArrayList<>();
        Object crudo = snap.get("habilidades");
        if (crudo instanceof List<?>) {
            for (Object valor : (List<?>) crudo) {
                if (valor instanceof String) habilidades.add((String) valor);
            }
        }
        return new Perfil(snap.getString("nombre"), snap.getString("descripcion"),
                habilidades, snap.getString("institucion"),
                !snap.getMetadata().isFromCache() && !snap.getMetadata().hasPendingWrites());
    }

    public Suscripcion escuchar(String uid, Receptor<Perfil> receptor) {
        ListenerRegistration registro = db().collection(COLLECTION_NAME).document(uid)
                .addSnapshotListener(MetadataChanges.INCLUDE, (snap, error) -> {
                    if (error != null) {
                        receptor.recibir(Resultado.fallo(ErroresFirebase.mensaje(error)));
                        return;
                    }
                    if (snap != null) receptor.recibir(Resultado.exito(convertir(snap)));
                });
        return registro::remove;
    }

    public void obtener(String uid, Receptor<Perfil> receptor) {
        db().collection(COLLECTION_NAME).document(uid).get(Source.SERVER).addOnCompleteListener(t -> {
            if (!t.isSuccessful()) {
                receptor.recibir(Resultado.fallo(ErroresFirebase.mensaje(t.getException())));
                return;
            }
            receptor.recibir(Resultado.exito(convertir(t.getResult())));
        });
    }

    public void guardarNombre(String uid, String nombre, Receptor<Void> receptor) {
        escribir(uid, "nombre", nombre, resultado -> {
            if (!resultado.esExitoso()) { receptor.recibir(resultado); return; }
            FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();
            if (usuario == null || !uid.equals(usuario.getUid())) {
                receptor.recibir(Resultado.fallo("Tu sesión cambió. Vuelve a iniciar sesión."));
                return;
            }
            UserProfileChangeRequest cambios = new UserProfileChangeRequest.Builder()
                    .setDisplayName(nombre).build();
            usuario.updateProfile(cambios).addOnCompleteListener(t -> receptor.recibir(
                    t.isSuccessful() ? Resultado.exito(null) : Resultado.fallo(
                            "El nombre se guardó en Perfil. Vuelve a guardarlo para actualizar también el acceso.")));
        });
    }

    public void guardarInstitucion(String uid, String institucion, Receptor<Void> receptor) {
        escribir(uid, "institucion", institucion, receptor);
    }

    public void guardarDescripcion(String uid, String descripcion, Receptor<Void> receptor) {
        escribir(uid, "descripcion", descripcion, receptor);
    }

    public void agregarHabilidad(String uid, String habilidad, Receptor<Void> receptor) {
        escribir(uid, "habilidades", FieldValue.arrayUnion(habilidad), receptor);
    }

    public void quitarHabilidad(String uid, String habilidad, Receptor<Void> receptor) {
        escribir(uid, "habilidades", FieldValue.arrayRemove(habilidad), receptor);
    }

    private void escribir(String uid, String campo, Object valor, Receptor<Void> receptor) {
        FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();
        if (usuario == null || !usuario.getUid().equals(uid)) {
            receptor.recibir(Resultado.fallo("Tu sesión no es válida. Vuelve a iniciar sesión."));
            return;
        }
        Task<Void> tarea = db().collection(COLLECTION_NAME).document(uid)
                .set(Collections.singletonMap(campo, valor), SetOptions.merge());
        tarea.addOnCompleteListener(t -> receptor.recibir(t.isSuccessful() ? Resultado.exito(null)
                : Resultado.fallo(ErroresFirebase.mensaje(t.getException()))));
    }
}
