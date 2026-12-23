package app.mirsal.chat;

import android.util.Base64;
import org.json.JSONObject;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.interfaces.*;
import java.security.spec.*;
import javax.crypto.*;
import javax.crypto.spec.*;

public final class CryptoManager {
    private static final byte[] SALT = "mirsal-keywrap-v1".getBytes(StandardCharsets.UTF_8);
    private static final SecureRandom RANDOM = new SecureRandom();
    private CryptoManager() {}

    private static byte[] b64(String s) { return Base64.decode(s, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING); }
    private static String b64(byte[] b) { return Base64.encodeToString(b, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING); }
    private static byte[] fixed(BigInteger n) {
        byte[] raw=n.toByteArray(), out=new byte[32];
        int len=Math.min(raw.length,32);
        System.arraycopy(raw,raw.length-len,out,32-len,len);
        return out;
    }
    private static BigInteger integer(String s) { return new BigInteger(1,b64(s)); }

    public static JSONObject newIdentity() throws Exception {
        KeyPairGenerator g=KeyPairGenerator.getInstance("EC");
        g.initialize(new ECGenParameterSpec("secp256r1"),RANDOM);
        KeyPair p=g.generateKeyPair();
        ECPublicKey pub=(ECPublicKey)p.getPublic();
        ECPrivateKey priv=(ECPrivateKey)p.getPrivate();
        JSONObject publicJwk=new JSONObject();
        publicJwk.put("kty","EC"); publicJwk.put("crv","P-256");
        publicJwk.put("x",b64(fixed(pub.getW().getAffineX())));
        publicJwk.put("y",b64(fixed(pub.getW().getAffineY())));
        JSONObject privateJwk=new JSONObject(publicJwk.toString());
        privateJwk.put("d",b64(fixed(priv.getS())));
        JSONObject out=new JSONObject();
        out.put("public",publicJwk.toString()); out.put("private",privateJwk.toString());
        return out;
    }

    public static SecretKey passwordWrapKey(String email,String password) throws Exception {
        byte[] salt=("mirsal-v1|"+email.toLowerCase()).getBytes(StandardCharsets.UTF_8);
        PBEKeySpec spec=new PBEKeySpec(password.toCharArray(),salt,150000,512);
        byte[] bits=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        spec.clearPassword();
        byte[] key=new byte[32]; System.arraycopy(bits,32,key,0,32);
        return new SecretKeySpec(key,"AES");
    }

    public static JSONObject encrypt(String plain,SecretKey key) throws Exception {
        byte[] iv=new byte[12]; RANDOM.nextBytes(iv);
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,key,new GCMParameterSpec(128,iv));
        JSONObject o=new JSONObject(); o.put("ciphertext",Base64.encodeToString(c.doFinal(plain.getBytes(StandardCharsets.UTF_8)),Base64.NO_WRAP));
        o.put("iv",Base64.encodeToString(iv,Base64.NO_WRAP)); return o;
    }
    public static JSONObject encryptBytes(byte[] plain,SecretKey key) throws Exception {
        byte[] iv=new byte[12];RANDOM.nextBytes(iv);
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,key,new GCMParameterSpec(128,iv));
        JSONObject o=new JSONObject();o.put("ciphertext",Base64.encodeToString(c.doFinal(plain),Base64.NO_WRAP));
        o.put("iv",Base64.encodeToString(iv,Base64.NO_WRAP));return o;
    }
    public static byte[] decryptBytes(byte[] cipher,String iv,SecretKey key) throws Exception {
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)));
        return c.doFinal(cipher);
    }
    public static String decrypt(String cipher,String iv,SecretKey key) throws Exception {
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)));
        return new String(c.doFinal(Base64.decode(cipher,Base64.NO_WRAP)),StandardCharsets.UTF_8);
    }

    private static ECParameterSpec params() throws Exception {
        AlgorithmParameters a=AlgorithmParameters.getInstance("EC");
        a.init(new ECGenParameterSpec("secp256r1"));
        return a.getParameterSpec(ECParameterSpec.class);
    }
    private static PrivateKey privateKey(String jwk) throws Exception {
        JSONObject j=new JSONObject(jwk);
        return KeyFactory.getInstance("EC").generatePrivate(new ECPrivateKeySpec(integer(j.getString("d")),params()));
    }
    private static PublicKey publicKey(String jwk) throws Exception {
        JSONObject j=new JSONObject(jwk);
        ECPoint point=new ECPoint(integer(j.getString("x")),integer(j.getString("y")));
        return KeyFactory.getInstance("EC").generatePublic(new ECPublicKeySpec(point,params()));
    }
    private static SecretKey sharedKey(String privateJwk,String publicJwk) throws Exception {
        KeyAgreement ka=KeyAgreement.getInstance("ECDH");
        ka.init(privateKey(privateJwk)); ka.doPhase(publicKey(publicJwk),true);
        byte[] secret=ka.generateSecret();
        Mac mac=Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SALT,"HmacSHA256"));
        byte[] prk=mac.doFinal(secret);
        mac.init(new SecretKeySpec(prk,"HmacSHA256"));
        mac.update(new byte[]{1});
        return new SecretKeySpec(mac.doFinal(),"AES");
    }
    public static JSONObject wrapConversationKey(byte[] raw,String myPrivate,String theirPublic) throws Exception {
        return encrypt(Base64.encodeToString(raw,Base64.NO_WRAP),sharedKey(myPrivate,theirPublic));
    }
    public static byte[] unwrapConversationKey(String wrapped,String iv,String myPrivate,String wrapperPublic) throws Exception {
        return Base64.decode(decrypt(wrapped,iv,sharedKey(myPrivate,wrapperPublic)),Base64.NO_WRAP);
    }
    public static byte[] randomConversationKey() {
        byte[] key=new byte[32]; RANDOM.nextBytes(key); return key;
    }
}