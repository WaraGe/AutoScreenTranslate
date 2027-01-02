// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import com.google.android.gms.tasks.Task;
import com.google.mlkit.common.model.RemoteModelManager;
import com.google.mlkit.nl.translate.TranslateRemoteModel;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;
import java.util.EnumSet;

final class OfflinePacks {
    private OfflinePacks() {}

    static Translator client(ReadingMode source, ReadingMode target) {
        return Translation.getClient(new TranslatorOptions.Builder()
                .setSourceLanguage(source.code).setTargetLanguage(target.code).build());
    }

    static TranslateRemoteModel model(ReadingMode mode) {
        return new TranslateRemoteModel.Builder(mode.code).build();
    }

    // English is the pivot, so it never needs its own pack.
    static Task<EnumSet<ReadingMode>> installed() {
        return RemoteModelManager.getInstance().getDownloadedModels(TranslateRemoteModel.class)
                .onSuccessTask(models -> {
                    EnumSet<ReadingMode> result = EnumSet.of(ReadingMode.ENGLISH);
                    for (TranslateRemoteModel item : models)
                        for (ReadingMode mode : ReadingMode.values())
                            if (mode.code.equals(item.getLanguage())) result.add(mode);
                    return com.google.android.gms.tasks.Tasks.forResult(result);
                });
    }
}
