package com.benjvmin243.sem2;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import android.util.Base64;
public final class SupabaseAuthBridge {
 private static final String URL_BASE="https://hwslyepdwhtgqdbvkzbo.supabase.co";
 private static final String KEY="sb_publishable_cYWtdW9Fpvwxar7xqD3QPA_5t7kLksy";
 private static final String REDIRECT="sem2reader://auth/callback";
 private final Activity activity;private final WebView webView;private final SupabaseSecureStore store;
 private volatile String accessToken,refreshToken,email="Not signed in";private volatile long expiresAt;
 public SupabaseAuthBridge(Activity a,WebView w){activity=a;webView=w;store=new SupabaseSecureStore(a);
  accessToken=store.get("access_token");refreshToken=store.get("refresh_token");
  try{expiresAt=Long.parseLong(store.get("expires_at"));}catch(Exception ignored){expiresAt=0L;}}
 private JSONObject request(String path,JSONObject body,String bearer)throws Exception{
  HttpURLConnection c=(HttpURLConnection)new URL(URL_BASE+"/auth/v1/"+path).openConnection();c.setRequestMethod("POST");
  c.setConnectTimeout(15000);c.setReadTimeout(30000);c.setDoOutput(true);c.setRequestProperty("apikey",KEY);
  c.setRequestProperty("Content-Type","application/json");c.setRequestProperty("Accept","application/json");
  if(bearer!=null)c.setRequestProperty("Authorization","Bearer "+bearer);
  try(OutputStream o=c.getOutputStream()){o.write(body.toString().getBytes(StandardCharsets.UTF_8));}
  int s=c.getResponseCode();InputStream in=s>=200&&s<300?c.getInputStream():c.getErrorStream();StringBuilder raw=new StringBuilder();
  if(in!=null)try(BufferedReader r=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){String l;while((l=r.readLine())!=null)raw.append(l);}
  c.disconnect();JSONObject j=new JSONObject(raw.length()==0?"{}":raw.toString());
  if(s<200||s>=300)throw new IllegalStateException(j.optString("msg",j.optString("message",j.optString("error_description",j.optString("error","Authentication failed ("+s+")")))));
  return j;
 }
 private synchronized void saveSession(JSONObject j){
  String a=j.optString("access_token",null),r=j.optString("refresh_token",null);
  if(a==null||a.trim().isEmpty())throw new IllegalStateException("Supabase did not return an access token.");
  if(r==null||r.trim().isEmpty())r=refreshToken;
  if(r==null||r.trim().isEmpty())throw new IllegalStateException("Supabase did not return a refresh token.");
  accessToken=a;refreshToken=r;expiresAt=j.optLong("expires_at",System.currentTimeMillis()/1000L+j.optLong("expires_in",3600L));
  store.put("access_token",a);store.put("refresh_token",r);store.put("expires_at",Long.toString(expiresAt));
  JSONObject u=j.optJSONObject("user");if(u!=null)email=u.optString("email","Signed in");
 }
 private synchronized void clearSession(){accessToken=null;refreshToken=null;expiresAt=0L;email="Not signed in";store.remove("access_token");store.remove("refresh_token");store.remove("expires_at");}
 @JavascriptInterface public String getStatus(){try{return new JSONObject().put("email",email).put("signedIn",accessToken!=null).toString();}catch(Exception e){return "{\"email\":\"Not signed in\",\"signedIn\":false}";}}
 public void restoreSession(){new Thread(()->{try{
  if(refreshToken==null||refreshToken.trim().isEmpty()){notifyPage("Not signed in.",true);return;}
  if(accessToken!=null&&expiresAt>System.currentTimeMillis()/1000L+90L){notifyPage("Secure session restored.",true);return;}
  saveSession(request("token?grant_type=refresh_token",new JSONObject().put("refresh_token",refreshToken),null));
  notifyPage("Secure session refreshed.",true);
 }catch(Exception e){clearSession();notifyPage("Saved session expired. Please sign in again.",false);}}).start();}
 private void notifyPage(String message,boolean success){try{JSONObject p=new JSONObject().put("message",message).put("success",success).put("email",email);
  activity.runOnUiThread(()->webView.evaluateJavascript("window.onNativeAuth && window.onNativeAuth("+JSONObject.quote(p.toString())+")",null));
 }catch(Exception ignored){}}
 @JavascriptInterface public void signUp(String name,String userEmail,String password){new Thread(()->{try{
  JSONObject body=new JSONObject().put("email",userEmail.trim()).put("password",password).put("data",new JSONObject().put("full_name",name.trim()));
  JSONObject j=request("signup?redirect_to="+URLEncoder.encode(REDIRECT,"UTF-8"),body,null);if(j.has("access_token"))saveSession(j);
  notifyPage(j.has("access_token")?"Account created and signed in.":"Registration submitted. Check your email to verify your account.",true);
 }catch(Exception e){notifyPage(e.getMessage(),false);}}).start();}
 @JavascriptInterface public void signIn(String userEmail,String password){new Thread(()->{try{
  saveSession(request("token?grant_type=password",new JSONObject().put("email",userEmail.trim()).put("password",password),null));notifyPage("Signed in successfully.",true);
 }catch(Exception e){notifyPage(e.getMessage(),false);}}).start();}
 @JavascriptInterface public void launchGoogle(){try{
  byte[] bytes=new byte[32];new SecureRandom().nextBytes(bytes);String verifier=Base64.encodeToString(bytes,Base64.URL_SAFE|Base64.NO_WRAP|Base64.NO_PADDING);
  byte[] digest=MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII));
  String challenge=Base64.encodeToString(digest,Base64.URL_SAFE|Base64.NO_WRAP|Base64.NO_PADDING);store.put("pkce_verifier",verifier);
  String u=URL_BASE+"/auth/v1/authorize?provider=google&redirect_to="+URLEncoder.encode(REDIRECT,"UTF-8")+
   "&code_challenge="+URLEncoder.encode(challenge,"UTF-8")+"&code_challenge_method=S256";
  activity.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u)));notifyPage("Opening Google sign-in…",true);
 }catch(Exception e){notifyPage(e.getMessage(),false);}}
 public void handleCallback(Uri uri){if(uri==null||!"sem2reader".equals(uri.getScheme())||!"auth".equals(uri.getHost()))return;
  new Thread(()->{try{
   String error=uri.getQueryParameter("error_description");if(error==null)error=uri.getQueryParameter("error");if(error!=null)throw new IllegalStateException(error);
   String hash=uri.getQueryParameter("token_hash");if(hash!=null){saveSession(request("verify",new JSONObject().put("token_hash",hash).put("type",uri.getQueryParameter("type")==null?"signup":uri.getQueryParameter("type")),null));notifyPage("Email verified and signed in.",true);return;}
   String code=uri.getQueryParameter("code");if(code==null)throw new IllegalStateException("No authorization code was returned.");
   String verifier=store.get("pkce_verifier");if(verifier==null)throw new IllegalStateException("Sign-in expired. Please try again.");
   saveSession(request("token?grant_type=pkce",new JSONObject().put("auth_code",code).put("code_verifier",verifier),null));
   store.remove("pkce_verifier");notifyPage("Google sign-in successful.",true);
  }catch(Exception e){notifyPage(e.getMessage(),false);}}).start();}
 @JavascriptInterface public void signOut(){new Thread(()->{try{if(accessToken!=null)request("logout",new JSONObject(),accessToken);notifyPage("Signed out.",true);}
  catch(Exception e){notifyPage("Signed out locally; server revocation was not confirmed.",false);}
  finally{clearSession();store.remove("pkce_verifier");}}).start();}
}