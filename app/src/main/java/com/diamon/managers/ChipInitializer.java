package com.diamon.managers;

import com.diamon.chip.ChipPic;
import com.diamon.excepciones.ChipConfigurationException;
import com.diamon.nucleo.Protocolo;

import java.util.concurrent.Executor;
import java.util.function.Consumer;

/** La última selección es la única que puede habilitar las operaciones del K150. */
final class ChipInitializer {
    private final Executor serial;
    private final Executor ui;
    private volatile int generation;

    ChipInitializer(Executor serial, Executor ui) {
        this.serial = serial;
        this.ui = ui;
    }

    // Las solicitudes y cancelaciones proceden del hilo de la interfaz.
    void select(Protocolo protocol, ChipPic chip, Consumer<Boolean> onReady) {
        int request = ++generation;
        serial.execute(() -> {
            if (request != generation) return;
            boolean success;
            try {
                success = protocol.iniciarVariablesDeProgramacion(chip);
            } catch (ChipConfigurationException | RuntimeException failure) {
                success = false;
            }
            boolean result = success;
            ui.execute(() -> {
                if (request == generation) onReady.accept(result);
            });
        });
    }

    void cancel() {
        generation++;
    }
}
