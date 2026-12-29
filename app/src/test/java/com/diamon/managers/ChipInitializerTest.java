package com.diamon.managers;

import com.diamon.chip.ChipPic;
import com.diamon.nucleo.Protocolo;

import org.junit.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Queue;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.*;

public class ChipInitializerTest {
    private final Queue<Runnable> serial = new ArrayDeque<>();
    private final Queue<Runnable> ui = new ArrayDeque<>();
    private final ChipInitializer initializer = new ChipInitializer(serial::add, ui::add);
    private final Protocolo protocol = mock(Protocolo.class);
    private final ChipPic chip = mock(ChipPic.class);
    private final List<Boolean> results = new ArrayList<>();

    @Test
    public void onlyLatestSelectionIsSentAndCallbackIsPostedToUi() throws Exception {
        ChipPic old = mock(ChipPic.class);
        when(protocol.iniciarVariablesDeProgramacion(chip)).thenReturn(true);
        initializer.select(protocol, old, results::add);
        initializer.select(protocol, chip, results::add);
        verifyNoInteractions(protocol);
        serial.remove().run();
        serial.remove().run();
        verify(protocol, never()).iniciarVariablesDeProgramacion(old);
        verify(protocol).iniciarVariablesDeProgramacion(chip);
        assertTrue(results.isEmpty());
        ui.remove().run();
        assertEquals(Collections.singletonList(true), results);
    }

    @Test
    public void disconnectInvalidatesBothQueuedWorkAndQueuedResults() throws Exception {
        initializer.select(protocol, chip, results::add);
        serial.remove().run();
        initializer.cancel();
        ui.remove().run();
        initializer.select(protocol, chip, results::add);
        initializer.cancel();
        serial.remove().run();
        verify(protocol, times(1)).iniciarVariablesDeProgramacion(chip);
        assertTrue(results.isEmpty());
        assertTrue(ui.isEmpty());
    }

    @Test
    public void lateSuccessCannotOverrideMoreRecentFailure() throws Exception {
        when(protocol.iniciarVariablesDeProgramacion(chip))
                .thenReturn(true).thenThrow(new IllegalStateException());
        initializer.select(protocol, chip, results::add);
        serial.remove().run();
        initializer.select(protocol, chip, results::add);
        serial.remove().run();
        ui.remove().run();
        ui.remove().run();
        assertEquals(Collections.singletonList(false), results);
    }
}
