package cl.workco.app.data;

import cl.workco.app.model.Comunidad;
import cl.workco.app.model.Proyecto;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;
import cl.workco.app.model.Validaciones;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ComunidadRepositorio {
    private FirebaseFirestore db;

    private FirebaseFirestore db() {
        if (db == null) db = FirebaseFirestore.getInstance();
        return db;
    }

    public void cargar(String institucion, Receptor<Comunidad> receptor) {
        if (!Validaciones.institucion(institucion)) {
            receptor.recibir(Resultado.fallo("Selecciona tu institución en Perfil."));
            return;
        }
        db().collection("proyectos").whereEqualTo("institucion", institucion)
                .get(Source.SERVER).addOnCompleteListener(t -> {
            if (!t.isSuccessful()) { receptor.recibir(Resultado.fallo(ErroresFirebase.mensaje(t.getException()))); return; }
            List<Proyecto> proyectos = new ArrayList<>();
            Set<String> uids = new HashSet<>();
            for (DocumentSnapshot doc : t.getResult().getDocuments()) {
                Proyecto p = doc.toObject(Proyecto.class);
                if (p == null) continue;
                p.setId(doc.getId());
                proyectos.add(p);
                if (p.getUserId() != null) uids.add(p.getUserId());
            }
            cargarAutores(proyectos, uids, receptor);
        });
    }

    private void cargarAutores(List<Proyecto> proyectos, Set<String> uids, Receptor<Comunidad> receptor) {
        Map<String, String> autores = new HashMap<>();
        if (uids.isEmpty()) { receptor.recibir(Resultado.exito(new Comunidad(proyectos, autores))); return; }
        int[] pendientes = {uids.size()};
        for (String uid : uids) {
            db().collection("usuarios").document(uid).get().addOnCompleteListener(t -> {
                if (t.isSuccessful() && t.getResult() != null) {
                    String nombre = t.getResult().getString("nombre");
                    if (nombre != null && !nombre.trim().isEmpty()) autores.put(uid, nombre.trim());
                }
                if (--pendientes[0] == 0) receptor.recibir(Resultado.exito(new Comunidad(proyectos, autores)));
            });
        }
    }
}
