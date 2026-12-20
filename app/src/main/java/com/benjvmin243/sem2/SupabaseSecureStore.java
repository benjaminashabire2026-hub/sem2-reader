package com.benjvmin243.sem2;
import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
public final class SupabaseSecureStore {
 private final SharedPreferences prefs;
 private static final String ALIAS="sem2reader_supabase_auth_v1";
 public SupabaseSecureStore(Context c){prefs=c.getSharedPreferences("sem2reader_secure_auth",Context.MODE_PRIVATE);}
 private SecretKey key() throws Exception {
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(ks.containsAlias(ALIAS))return (SecretKey)ks.getKey(ALIAS,null);
  KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
  g.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
   .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
   .setKeySize(256).setRandomizedEncryptionRequired(true).build());return g.generateKey();
 }
 public synchronized void put(String n,String v){try{Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());
  prefs.edit().putString(n+".iv",Base64.encodeToString(c.getIV(),Base64.NO_WRAP))
   .putString(n+".data",Base64.encodeToString(c.doFinal(v.getBytes(StandardCharsets.UTF_8)),Base64.NO_WRAP)).commit();
 }catch(Exception e){throw new IllegalStateException("Could not securely store authentication data",e);}}
 public synchronized String get(String n){String iv=prefs.getString(n+".iv",null),d=prefs.getString(n+".data",null);if(iv==null||d==null)return null;
  try{Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)));
   return new String(c.doFinal(Base64.decode(d,Base64.NO_WRAP)),StandardCharsets.UTF_8);
  }catch(Exception e){remove(n);return null;}}
 public synchronized void remove(String n){prefs.edit().remove(n+".iv").remove(n+".data").commit();}
}