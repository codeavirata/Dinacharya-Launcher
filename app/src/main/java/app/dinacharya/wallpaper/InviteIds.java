package app.dinacharya.wallpaper;

import android.content.Context;
import android.provider.Settings;

/** Builds the invite client with the phone's id and the account's id (both hashed, see {@link DeviceKey}) added to every call. Never throws. */
final class InviteIds {
    private InviteIds() {
    }

    static InviteClient client(Context c) {
        InviteClient api = new InviteClient(new Http.Url(6000, 8000), InviteClient.BASE);
        try {
            Context app = c.getApplicationContext();
            String id = Settings.Secure.getString(app.getContentResolver(), Settings.Secure.ANDROID_ID);
            api.keys(DeviceKey.hardware(id), DeviceKey.account(new AccountStore(app).sub()));
        } catch (RuntimeException e) {
            // the random id of the install alone still works
        }
        return api;
    }
}
