package cl.workco.app.view;

import android.app.Activity;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import cl.workco.app.R;
import java.util.ArrayList;
import java.util.Arrays;

final class SelectorInstitucion {
    private SelectorInstitucion() { }

    static void preparar(Activity activity, Spinner spinner) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(activity,
                android.R.layout.simple_spinner_item,
                new ArrayList<>(Arrays.asList(activity.getResources()
                        .getStringArray(R.array.instituciones_educativas))));
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    static String valor(Spinner spinner) {
        return spinner.getSelectedItemPosition() <= 0 ? "" : spinner.getSelectedItem().toString();
    }

    @SuppressWarnings("unchecked")
    static void seleccionar(Spinner spinner, String valor) {
        ArrayAdapter<String> adapter = (ArrayAdapter<String>) spinner.getAdapter();
        int posicion = valor == null || valor.isEmpty() ? 0 : adapter.getPosition(valor);
        if (posicion < 0) { adapter.add(valor); posicion = adapter.getPosition(valor); }
        spinner.setSelection(posicion);
    }
}
