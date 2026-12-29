package com.diamon.managers;

import android.content.ActivityNotFoundException;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.diamon.pic.R;

import org.junit.Test;

import static org.mockito.Mockito.*;

@SuppressWarnings("unchecked")
public class DocumentPickerTest {
    private final AppCompatActivity activity = mock(AppCompatActivity.class);
    private final ActivityResultLauncher<String[]> open = mock(ActivityResultLauncher.class);
    private final ActivityResultLauncher<String> content = mock(ActivityResultLauncher.class);
    private final FileManager.FileLoadListener listener = mock(FileManager.FileLoadListener.class);

    private FileManager createManager() {
        doReturn(open).when(activity).registerForActivityResult(
                any(ActivityResultContracts.OpenDocument.class), any());
        doReturn(content).when(activity).registerForActivityResult(
                any(ActivityResultContracts.GetContent.class), any());
        FileManager manager = new FileManager(activity);
        manager.initialize();
        manager.setFileLoadListener(listener);
        return manager;
    }

    @Test
    public void defaultPickerNeedsNoFallback() {
        createManager().openFilePicker();
        verify(open).launch(any(String[].class));
        verifyNoInteractions(content, listener);
    }

    @Test
    public void missingDocumentsUiFallsBackToContent() {
        doThrow(new ActivityNotFoundException()).when(open).launch(any(String[].class));
        createManager().openFilePicker();
        verify(content).launch("*/*");
        verifyNoInteractions(listener);
    }

    @Test
    public void noAvailablePickerReportsOneError() {
        when(activity.getString(R.string.file_picker_unavailable)).thenReturn("No picker");
        doThrow(new ActivityNotFoundException()).when(open).launch(any(String[].class));
        doThrow(new SecurityException()).when(content).launch("*/*");
        createManager().openFilePicker();
        verify(listener).onFileLoadError("No picker");
    }

    @Test
    public void missingCreateDocumentIsReportedForBothFormats() {
        when(activity.getString(R.string.file_export_unavailable)).thenReturn("No export");
        doReturn(content).when(activity).registerForActivityResult(
                any(ActivityResultContracts.CreateDocument.class), any());
        doThrow(new ActivityNotFoundException()).when(content).launch(anyString());
        HexExportManager export = new HexExportManager(activity);
        HexExportManager.ExportListener errors = mock(HexExportManager.ExportListener.class);
        export.initialize();
        export.setExportListener(errors);
        export.exportAsBinary(new byte[]{1}, "copy");
        export.exportAsHex(new byte[]{2}, "copy");
        verify(errors, times(2)).onExportError("No export");
    }
}
