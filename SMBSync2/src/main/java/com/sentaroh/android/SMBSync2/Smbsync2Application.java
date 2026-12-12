/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to
the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A
PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.

*/
package com.sentaroh.android.SMBSync2;

import android.app.Application;
import android.content.Context;

/**
 * phase29 (targetSdk 33, per-app language): the app acquires its first
 * Application subclass. ONE job: seed/reconcile the per-app locale store
 * from the legacy settings_screen_theme_language preference BEFORE any
 * activity attaches (attachBaseContext ordering — GlobalParameters'
 * syncAppLocalesFromLegacyPref performs the one-shot legacy->OS
 * migration and the app-pref->legacy back-sync; the PRECEDENCE decision
 * is documented there and in the phase29 commit).
 *
 * The manifest also declares appcompat's AppLocalesMetadataHolderService
 * (android.app.localeConfig + autoStoreLocales): on API <33 THAT
 * service's metadata opts the app into appcompat's automatic backing
 * store for per-app locales, so a <33 process death does not forget the
 * choice; on 33+ the system's own per-app locale store is used and this
 * class only reconciles.
 */
public class Smbsync2Application extends Application {

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        GlobalParameters.syncAppLocalesFromLegacyPref(base);
    }
}
