package app.dinacharya.wallpaper;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

/** Opens the Circle tab on the code of a link such as dinacharya://circle/ABCD2345. Shows nothing itself; the app asks before anything is joined. */
public class CircleLinkActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        try {
            Uri u = getIntent() == null ? null : getIntent().getData();
            String code = u == null ? "" : CircleClient.code(u.getLastPathSegment());
            startActivity(new Intent(this, MainActivity.class).putExtra(MainActivity.EXTRA_OPEN, "circle/" + code).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException e) {
            CrashLog.note(this, "circle link", e);
        }
        finish();
    }
}
