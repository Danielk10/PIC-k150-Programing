package com.diamon.managers;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.usb.UsbManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.diamon.chip.ChipPic;
import com.diamon.protocolo.ProtocoloP18A;
import com.diamon.protocolo.TipoProtocolo;
import com.diamon.pic.R;
import com.hoho.android.usbserial.driver.UsbSerialDriver;
import com.hoho.android.usbserial.driver.UsbSerialPort;
import com.hoho.android.usbserial.driver.UsbSerialProber;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Gestor de conexiones USB para comunicacion con el programador PIC K150.
 * 
 * Maneja la deteccion de dispositivos USB, permisos y configuracion del puerto
 * serial.
 * Usa SafeBroadcastManager para registro seguro de BroadcastReceivers.
 */
public class UsbConnectionManager {

    private static final String TAG = "UsbConnectionManager";
    private static final String ACTION_USB_PERMISSION = "com.diamon.pic.USB_PERMISSION";

    // Parametros de configuracion del puerto serial
    private static final int BAUD_RATE = 19200;
    private static final int DATA_BITS = 8;
    private static final int STOP_BITS = UsbSerialPort.STOPBITS_1;
    private static final int PARITY = UsbSerialPort.PARITY_NONE;

    private final Context context;
    private final SafeBroadcastManager broadcastManager;
    private final Handler mainHandler;
    private UsbManager usbManager;
    private UsbSerialPort usbSerialPort;
    private List<UsbSerialDriver> drivers;
    private volatile ProtocoloP18A protocolo;
    private final ExecutorService serial = Executors.newSingleThreadExecutor(
            task -> new Thread(task, "K150-USB"));
    private final ChipInitializer initializer;
    private volatile boolean released;
    private volatile boolean disconnecting;
    private TipoProtocolo tipoProtocolo = TipoProtocolo.P18A;

    // Interfaz para notificar eventos de conexion
    private UsbConnectionListener connectionListener;

    /** Interfaz para manejar eventos de conexion USB */
    public interface UsbConnectionListener {
        void onConnected();

        void onDisconnected();

        void onConnectionError(String errorMessage);
    }

    /** BroadcastReceiver para manejar permisos y desconexión física USB */
    private final BroadcastReceiver usbReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null) return;
            String action = intent.getAction();
            if (ACTION_USB_PERMISSION.equals(action)) {
                // Verificar que drivers no sea null antes de acceder
                if (drivers != null && !drivers.isEmpty()) {
                    UsbSerialDriver driver = drivers.get(0);
                    connectToDevice(driver);
                }
            } else if (UsbManager.ACTION_USB_DEVICE_DETACHED.equals(action)) {
                Log.d(TAG, "Detectada desconexión física de cable USB (ACTION_USB_DEVICE_DETACHED)");
                handleDeviceDetached();
            }
        }
    };

    /**
     * Constructor del gestor de conexiones USB
     *
     * @param context Contexto de la aplicacion
     */
    public UsbConnectionManager(Context context) {
        this.context = context;
        this.usbManager = (UsbManager) context.getSystemService(Context.USB_SERVICE);
        this.broadcastManager = new SafeBroadcastManager(context);
        this.mainHandler = new Handler(Looper.getMainLooper());
        initializer = new ChipInitializer(serial, mainHandler::post);
    }

    /**
     * Establece el listener para eventos de conexion
     *
     * @param listener Listener que sera notificado de eventos
     */
    public void setConnectionListener(UsbConnectionListener listener) {
        this.connectionListener = listener;
    }

    /**
     * Inicializa el gestor USB.
     * NOTA: El registro del BroadcastReceiver DEBE hacerse en el main thread,
     * pero el escaneo de drivers puede estar en background.
     * Esta funcion puede llamarse desde cualquier hilo.
     */
    public void initialize() {
        // Registrar el BroadcastReceiver en el hilo principal para evitar bloqueos del
        // binder
        mainHandler.post(() -> {
            if (released) return;
            IntentFilter filter = new IntentFilter(ACTION_USB_PERMISSION);
            filter.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
            boolean registered = broadcastManager.registerReceiver(usbReceiver, filter, false);
            if (!registered) {
                Log.w(TAG, "Failed to register USB receiver");
            }
        });

        // Escanear drivers USB en segundo plano
        drivers = UsbSerialProber.getDefaultProber().findAllDrivers(usbManager);

        // Solicitar permisos si hay dispositivos detectados (desde el hilo actual,
        // ya que requestPermission solo lanza un Intent)
        requestPermissionsIfNeeded();
    }

    /** Solicita permisos USB si hay dispositivos disponibles */
    private void requestPermissionsIfNeeded() {
        if (!released && drivers != null && !drivers.isEmpty()) {
            UsbSerialDriver driver = drivers.get(0);

            if (usbManager.hasPermission(driver.getDevice())) {
                // Ya tiene permisos, conectar directamente
                connectToDevice(driver);
            } else {
                // Solicitar permisos
                PendingIntent permissionIntent = PendingIntent.getBroadcast(
                        context,
                        0,
                        new Intent(ACTION_USB_PERMISSION),
                        PendingIntent.FLAG_IMMUTABLE);
                usbManager.requestPermission(driver.getDevice(), permissionIntent);
            }
        }
    }

    /**
     * Conecta al dispositivo USB programador
     *
     * @param driver Driver USB del dispositivo programador
     */
    private void connectToDevice(UsbSerialDriver driver) {
        if (driver == null) {
            notifyError(context.getString(R.string.driver_usb_no_disponible));
            return;
        }

        // La detección puede terminar después de onDestroy().
        mainHandler.post(() -> {
            if (!released) serial.execute(() -> openDevice(driver));
        });
    }

    private void openDevice(UsbSerialDriver driver) {
        if (released || disconnecting || isConnected()) return;
        try {
            // Verificar que el dispositivo tiene puertos
            if (driver.getPorts().isEmpty()) {
                notifyError(context.getString(R.string.dispositivo_sin_puertos_usb_di));
                return;
            }

            // Seleccionar el primer puerto
            usbSerialPort = driver.getPorts().get(0);

            // Abrir conexion
            android.hardware.usb.UsbDeviceConnection connection = usbManager.openDevice(driver.getDevice());
            if (connection == null) {
                cleanupConnection();
                notifyError(context.getString(R.string.error_de_conexion_usb));
                return;
            }
            usbSerialPort.open(connection);

            // Configurar parametros del puerto serial
            usbSerialPort.setParameters(BAUD_RATE, DATA_BITS, STOP_BITS, PARITY);

            // Crear e inicializar protocolo con reintentos universales
            ProtocoloP18A connected = new ProtocoloP18A(context, usbSerialPort, tipoProtocolo);
            if (!connected.iniciarProtocolo()) {
                cleanupConnection();
                notifyError(context.getString(R.string.error_inicializando_protocolo_));
                return;
            }

            // No exponer un puerto a medio inicializar al selector de chips.
            protocolo = connected;
            mainHandler.post(() -> {
                if (connectionListener != null && !disconnecting && protocolo == connected) {
                    connectionListener.onConnected();
                }
            });

        } catch (IOException e) {
            String mensajeError = context.getString(R.string.error_de_conexion_usb) + ": " + e.getMessage();
            cleanupConnection();
            notifyError(mensajeError);
        } catch (Exception e) {
            cleanupConnection();
            notifyError(context.getString(R.string.error_inesperado_durante_la_co));
        }
    }

    public void initializeChip(ChipPic chip, Consumer<Boolean> onReady) {
        ProtocoloP18A connected = protocolo;
        if (!isConnected() || connected == null) return;
        initializer.select(connected, chip, success -> {
            if (isConnected() && protocolo == connected) onReady.accept(success);
        });
    }

    public void readModel(Consumer<String> onReady) {
        ProtocoloP18A connected = protocolo;
        if (!isConnected() || connected == null) return;
        serial.execute(() -> {
            if (!isConnected() || protocolo != connected) return;
            String model = connected.obtenerVersionOModeloDelProgramador();
            mainHandler.post(() -> {
                if (isConnected() && protocolo == connected) onReady.accept(model);
            });
        });
    }

    /** Limpia el estado de conexion cuando ocurre un error o al desconectar */
    private synchronized void cleanupConnection() {
        if (protocolo != null) {
            try {
                protocolo.resetearComandos();
            } catch (Exception ignored) {
            }
        }
        if (usbSerialPort != null) {
            try {
                usbSerialPort.close();
            } catch (IOException e) {
                // Ignorar errores al cerrar
            }
            usbSerialPort = null;
        }
        protocolo = null;
    }

    /**
     * Limpia el puerto de forma inmediata cuando el dispositivo fue desconectado físicamente,
     * evitando intentar enviar comandos seriales a un puerto cerrado.
     */
    private synchronized void cleanupDisconnectedDevice() {
        if (usbSerialPort != null) {
            try {
                usbSerialPort.close();
            } catch (Exception ignored) {
            }
            usbSerialPort = null;
        }
        protocolo = null;
    }

    public void handleDeviceDetached() {
        disconnect(true);
    }

    /**
     * Notifica un error al listener en el hilo principal
     *
     * @param errorMessage Mensaje de error
     */
    private void notifyError(String errorMessage) {
        mainHandler.post(() -> {
            if (connectionListener != null) {
                connectionListener.onConnectionError(errorMessage);
            }
        });
    }

    /**
     * Obtiene el protocolo de comunicacion P18A
     *
     * @return Instancia del protocolo o null si no esta conectado
     */
    public ProtocoloP18A getProtocolo() {
        return protocolo;
    }

    /** Establece el tipo de protocolo a usar en la próxima conexión. */
    public void setTipoProtocolo(TipoProtocolo tipo) {
        this.tipoProtocolo = tipo;
    }

    /** Retorna el tipo de protocolo actual. */
    public TipoProtocolo getTipoProtocolo() {
        return tipoProtocolo;
    }

    /**
     * Verifica si hay una conexion activa
     *
     * @return true si esta conectado, false en caso contrario
     */
    public boolean isConnected() {
        return !released && !disconnecting && protocolo != null;
    }

    /**
     * Conecta o reconecta al programador USB si ya se cuenta con permisos.
     */
    public void connect() {
        if (isConnected()) {
            return;
        }
        new Thread(() -> {
            drivers = UsbSerialProber.getDefaultProber().findAllDrivers(usbManager);
            if (drivers == null || drivers.isEmpty()) {
                notifyError(context.getString(R.string.dispositivo_sin_puertos_usb_di));
                return;
            }
            requestPermissionsIfNeeded();
        }, "UsbConnectScanner").start();
    }

    /** Cierra la conexion USB y libera recursos */
    public void disconnect() {
        disconnect(false);
    }

    private void disconnect(boolean detached) {
        if (released || disconnecting) return;
        disconnecting = true;
        initializer.cancel();
        serial.execute(() -> {
            if (detached) cleanupDisconnectedDevice();
            else cleanupConnection();
            mainHandler.post(() -> {
                disconnecting = false;
                if (connectionListener != null) {
                    connectionListener.onDisconnected();
                }
            });
        });
    }

    /** Libera todos los recursos y desregistra el BroadcastReceiver */
    public void release() {
        if (released) return;
        released = true;
        connectionListener = null;
        initializer.cancel();
        serial.execute(this::cleanupConnection);
        serial.shutdown();

        // Usar SafeBroadcastManager para desregistro seguro
        broadcastManager.unregisterReceiver(usbReceiver);
    }
}
