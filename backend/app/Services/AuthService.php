<?php

namespace App\Services;

use App\Models\ApiTokenModel;
use App\Models\UserModel;
use DateTimeImmutable;
use DateTimeZone;

class AuthService
{
    private UserModel $userModel;
    private ApiTokenModel $tokenModel;

    private const TOKEN_TTL_DAYS = 7;

    public function __construct()
    {
        $this->userModel  = new UserModel();
        $this->tokenModel = new ApiTokenModel();
    }

    /**
     * Login menggunakan email atau NIM dan password.
     */
    public function login(string $identifier, string $password): array
    {
        $identifier = trim($identifier);

        if ($identifier === '' || $password === '') {
            return [
                'success' => false,
                'message' => 'Email/NIM dan password wajib diisi.',
            ];
        }

        $db = db_connect();

        $user = $db->table('users')
            ->groupStart()
                ->where('email', strtolower($identifier))
                ->orWhere('nim', $identifier)
            ->groupEnd()
            ->get()
            ->getRowArray();

        if (!$user || !password_verify($password, $user['password_hash'])) {
            return [
                'success' => false,
                'message' => 'Email/NIM atau password tidak sesuai.',
            ];
        }

        if ($user['status'] !== 'aktif') {
            return [
                'success' => false,
                'message' => 'Akun belum aktif atau belum terverifikasi.',
            ];
        }

        $tokenData = $this->createAccessToken((int) $user['id']);

        unset($user['password_hash']);

        return [
            'success' => true,
            'message' => 'Login berhasil.',
            'token'   => $tokenData['token'],
            'expires_at' => $tokenData['expires_at'],
            'user'    => $user,
        ];
    }

    /**
     * Membuat bearer token acak dan menyimpan hash-nya.
     */
    public function createAccessToken(int $userId): array
    {
        $plainToken = bin2hex(random_bytes(32));

        $tokenHash = hash('sha256', $plainToken);

        $now = new DateTimeImmutable(
            'now',
            new DateTimeZone('Asia/Jakarta')
        );

        $expiresAt = $now
            ->modify('+' . self::TOKEN_TTL_DAYS . ' days')
            ->format('Y-m-d H:i:s');

        $this->tokenModel->insert([
            'user_id'    => $userId,
            'token_hash' => $tokenHash,
            'expires_at' => $expiresAt,
            'revoked_at' => null,
            'created_at' => $now->format('Y-m-d H:i:s'),
        ]);

        return [
            'token'      => $plainToken,
            'expires_at' => $expiresAt,
        ];
    }

    /**
     * Memeriksa bearer token dan mengambil data pengguna.
     */
    public function findUserByToken(string $plainToken): ?array
    {
        if (!preg_match('/^[a-f0-9]{64}$/', $plainToken)) {
            return null;
        }

        $tokenHash = hash('sha256', $plainToken);

        $now = (new DateTimeImmutable(
            'now',
            new DateTimeZone('Asia/Jakarta')
        ))->format('Y-m-d H:i:s');

        $token = $this->tokenModel
            ->where('token_hash', $tokenHash)
            ->where('revoked_at', null)
            ->where('expires_at >', $now)
            ->first();

        if (!$token) {
            return null;
        }

        $user = $this->userModel->find($token['user_id']);

        if (!$user || $user['status'] !== 'aktif') {
            return null;
        }

        unset($user['password_hash']);

        return $user;
    }

    /**
     * Mencabut token ketika pengguna logout.
     */
    public function revokeToken(string $plainToken): bool
    {
        if (!preg_match('/^[a-f0-9]{64}$/', $plainToken)) {
            return false;
        }

        $tokenHash = hash('sha256', $plainToken);

        $now = (new DateTimeImmutable(
            'now',
            new DateTimeZone('Asia/Jakarta')
        ))->format('Y-m-d H:i:s');

        $this->tokenModel
            ->where('token_hash', $tokenHash)
            ->where('revoked_at', null)
            ->set(['revoked_at' => $now])
            ->update();

        return $this->tokenModel->db->affectedRows() > 0;
    }
}
