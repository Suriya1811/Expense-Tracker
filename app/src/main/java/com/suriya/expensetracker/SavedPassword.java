package com.suriya.expensetracker;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** The statement password, encrypted with a key that never leaves this phone. Kept out of the app's backups. */
final class SavedPassword {
    private static final String ALIAS="statement_password",FILE="statement_secret",VALUE="value",CIPHER="AES/GCM/NoPadding";

    private static SharedPreferences prefs(Context context){return context.getSharedPreferences(FILE,Context.MODE_PRIVATE);}
    private static SecretKey key() throws Exception{
        KeyStore store=KeyStore.getInstance("AndroidKeyStore");store.load(null);
        if(store.containsAlias(ALIAS))return (SecretKey)store.getKey(ALIAS,null);
        KeyGenerator generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return generator.generateKey();
    }
    static boolean exists(Context context){return prefs(context).contains(VALUE);}
    static void clear(Context context){prefs(context).edit().remove(VALUE).apply();}
    static boolean save(Context context,String password){
        try{
            Cipher cipher=Cipher.getInstance(CIPHER);cipher.init(Cipher.ENCRYPT_MODE,key());
            byte[] iv=cipher.getIV(),sealed=cipher.doFinal(password.getBytes(StandardCharsets.UTF_8)),all=Arrays.copyOf(iv,iv.length+sealed.length);System.arraycopy(sealed,0,all,iv.length,sealed.length);
            prefs(context).edit().putString(VALUE,Base64.encodeToString(all,Base64.NO_WRAP)).apply();return true;
        }catch(Exception e){return false;}
    }
    /** Empty when nothing is saved or it can no longer be read. */
    static String load(Context context){
        String value=prefs(context).getString(VALUE,"");if(value.isEmpty())return "";
        try{
            byte[] all=Base64.decode(value,Base64.NO_WRAP);Cipher cipher=Cipher.getInstance(CIPHER);cipher.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,all,0,12));
            return new String(cipher.doFinal(all,12,all.length-12),StandardCharsets.UTF_8);
        }catch(Exception e){return "";}
    }
}
