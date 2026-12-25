package com.lovissimi.widgets;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Bundle;
import android.widget.Toast;

/** Non-exported callback for Android's own installation permission and result. */
public class UpdateInstallActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Intent i=getIntent();
        int status=i.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE);
        try {
            if(status==PackageInstaller.STATUS_PENDING_USER_ACTION){
                Intent confirm=i.getParcelableExtra(Intent.EXTRA_INTENT);
                if(confirm!=null)startActivity(confirm);
            }else if(status==PackageInstaller.STATUS_SUCCESS){
                Toast.makeText(this,"Lovi Widget updated",Toast.LENGTH_SHORT).show();
            }else{
                Toast.makeText(this,"Update not completed. Try again.",Toast.LENGTH_LONG).show();
            }
        }finally{finish();}
    }
}
