package dev.kaike.territorio;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ConfiguracaoRelogio {

    /** "Hoje" é sempre o dia civil do Ceará, para a validação de datas futuras ser previsível. */
    @Bean
    Clock relogio(@Value("${territorio.fuso-horario:America/Fortaleza}") String fusoHorario) {
        return Clock.system(ZoneId.of(fusoHorario));
    }
}
