package br.com.prismaapi.model.mapper.texto;

import br.com.prismaapi.util.TextoUtil;
import org.mapstruct.Named;

public final class TextoMapper {

    private TextoMapper() {
    }

    @Named("textoOuNulo")
    public static String textoOuNulo(String texto) {
        return TextoUtil.textoOuNulo(texto);
    }
}