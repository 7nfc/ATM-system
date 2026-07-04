package com.atm.common.security;

import org.bouncycastle.jce.provider.BouncyCastleProvider;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.security.*;
import java.util.Base64;

/**
 * 加密工具类，提供AES和RSA加密解密功能
 * 使用BouncyCastle作为安全提供者
 */
public class CryptoUtil {
    // 静态初始化块，确保BouncyCastle提供者已安装
    static {
        if (Security.getProvider("BC") == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }
    // 加密算法常量
    public static final String AES_ALGORITHM = "AES";
    public static final String RSA_ALGORITHM = "RSA";
    // 密钥大小常量
    private static final int AES_KEY_SIZE = 128;
    private static final int RSA_KEY_SIZE = 2048;



    /**
     * AES加密方法
     * @param data 要加密的数据
     * @param key Base64编码的AES密钥
     * @return Base64编码的加密结果
     * @throws Exception 加密过程中可能出现的异常
     */
    public static String aesEncrypt(String data, String key) throws Exception {
        // key 是 Base64 字符串，先解码为字节数组
        byte[] keyBytes = Base64.getDecoder().decode(key);//转换为字节数组，避免编码问题
        SecretKeySpec secretKey = new SecretKeySpec(keyBytes, AES_ALGORITHM);//使用密钥字节数组创建密钥
        // 使用ECB模式和PKCS5Padding填充,Cipher.getInstance("算法/模式/填充方式")
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);//初始化加密模式，使用密钥
        byte[] encrypted = cipher.doFinal(data.getBytes("UTF-8"));
        // 加密结果再 Base64 编码返回
        return Base64.getEncoder().encodeToString(encrypted);
    }

    /**
     * AES解密方法
     * @param encryptedData Base64编码的加密数据
     * @param key Base64编码的AES密钥
     * @return 解密后的原始字符串
     * @throws Exception 解密过程中可能出现的异常
     */
    public static String aesDecrypt(String encryptedData, String key) throws Exception {
        // 密文先 Base64 解码
        byte[] decoded = Base64.getDecoder().decode(encryptedData);
        // 密钥也是 Base64 解码
        byte[] keyBytes = Base64.getDecoder().decode(key);
        SecretKeySpec secretKey = new SecretKeySpec(keyBytes, AES_ALGORITHM);
        // 解密模式和填充方式与加密时相同
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        // 初始化解密模式，使用密钥
        cipher.init(Cipher.DECRYPT_MODE, secretKey);
        // 执行解密操作
        byte[] decrypted = cipher.doFinal(decoded);
        return new String(decrypted, "UTF-8");
    }

    /**
     * 生成RSA密钥对
     * @return 生成的密钥对
     * @throws NoSuchAlgorithmException 算法不存在异常
     * @throws NoSuchProviderException 提供者不存在异常
     */
    public static KeyPair generateRSAKeyPair() throws NoSuchAlgorithmException, NoSuchProviderException {
        // 使用BouncyCastle提供者生成RSA密钥对
        KeyPairGenerator keyPairGen = KeyPairGenerator.getInstance(RSA_ALGORITHM, "BC");
        keyPairGen.initialize(RSA_KEY_SIZE, new SecureRandom());
        return keyPairGen.generateKeyPair();
    }

    /**
     * RSA加密方法
     * @param data 要加密的数据
     * @param publicKey 公钥
     * @return Base64编码的加密结果
     * @throws Exception 加密过程中可能出现的异常
     */
    public static String rsaEncrypt(String data, PublicKey publicKey) throws Exception {
        Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding"); // 使用默认提供者
        cipher.init(Cipher.ENCRYPT_MODE, publicKey);
        byte[] encrypted = cipher.doFinal(data.getBytes("UTF-8"));
        return Base64.getEncoder().encodeToString(encrypted);
    }

    /**
     * RSA解密方法
     * @param encryptedData Base64编码的加密数据
     * @param privateKey 私钥
     * @return 解密后的原始字符串
     * @throws Exception 解密过程中可能出现的异常
     */
    public static String rsaDecrypt(String encryptedData, PrivateKey privateKey) throws Exception {
        Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding"); // 使用默认提供者
        cipher.init(Cipher.DECRYPT_MODE, privateKey);
        byte[] decoded = Base64.getDecoder().decode(encryptedData);
        byte[] decrypted = cipher.doFinal(decoded);
        return new String(decrypted, "UTF-8");
    }
}