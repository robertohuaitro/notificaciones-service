package cl.partnercars.notificaciones.service;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class RenderizadorPlantillas {

    private static final Pattern VARIABLE = Pattern.compile("\\{\\{\\s*([A-Za-z0-9_]+)\\s*}}");

    public List<String> variablesFaltantes(Map<String, String> variables, String... textos) {
        Set<String> faltantes = new LinkedHashSet<>();
        for (String texto : textos) {
            Matcher coincidencia = VARIABLE.matcher(texto);
            while (coincidencia.find()) {
                String nombre = coincidencia.group(1);
                if (variables.get(nombre) == null) {
                    faltantes.add(nombre);
                }
            }
        }
        return new ArrayList<>(faltantes);
    }

    public String renderizar(String texto, Map<String, String> variables) {
        Matcher coincidencia = VARIABLE.matcher(texto);
        StringBuilder resultado = new StringBuilder();
        while (coincidencia.find()) {
            String valor = variables.get(coincidencia.group(1));
            coincidencia.appendReplacement(resultado, Matcher.quoteReplacement(valor));
        }
        coincidencia.appendTail(resultado);
        return resultado.toString();
    }
}
