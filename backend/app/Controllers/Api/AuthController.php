<?php

namespace App\Controllers\Api;

use CodeIgniter\RESTful\ResourceController;
use App\Services\AuthService;
use App\Services\RegistrationService;
use App\Services\PasswordResetService;

class AuthController extends ResourceController
{
    public function register()
    {
        $data = $this->request->getJSON(true);
        if (!is_array($data)) {
            return $this->failValidationErrors('Format JSON tidak valid.');
        }

        $result = (new RegistrationService())->register($data);
        return $this->respond($result, $result['success'] ? 201 : 400);
    }

    public function verifyOtp()
    {
        $data = $this->request->getJSON(true) ?? [];
        $result = (new RegistrationService())->verify(
            (string) ($data['email'] ?? ''),
            (string) ($data['otp'] ?? '')
        );

        return $this->respond($result, $result['success'] ? 200 : 400);
    }

    public function resendOtp()
    {
        $data = $this->request->getJSON(true) ?? [];
        $result = (new RegistrationService())->resend(
            (string) ($data['email'] ?? '')
        );

        return $this->respond($result, $result['success'] ? 200 : 400);
    }

    public function login()
    {
        $data = $this->request->getJSON(true) ?? [];
        $result = (new AuthService())->login(
            (string) ($data['identifier'] ?? ''),
            (string) ($data['password'] ?? '')
        );

        return $this->respond($result, $result['success'] ? 200 : 401);
    }

    public function me()
    {
        $token = $this->getBearerToken();
        $user = (new AuthService())->findUserByToken($token);

        if (!$user) {
            return $this->failUnauthorized('Token tidak valid atau kedaluwarsa.');
        }

        return $this->respond(['success' => true, 'user' => $user]);
    }

    public function logout()
    {
        $token = $this->getBearerToken();
        (new AuthService())->revokeToken($token);

        return $this->respond(['success' => true, 'message' => 'Logout berhasil.']);
    }

    public function forgotPassword()
    {
        $data = $this->request->getJSON(true) ?? [];
        $result = (new PasswordResetService())->forgotPassword(
            (string) ($data['email'] ?? '')
        );

        return $this->respond($result, $result['success'] ? 200 : 400);
    }

    public function verifyResetOtp()
    {
        $data = $this->request->getJSON(true) ?? [];
        $result = (new PasswordResetService())->verifyResetOtp(
            (string) ($data['email'] ?? ''),
            (string) ($data['otp'] ?? '')
        );

        return $this->respond($result, $result['success'] ? 200 : 400);
    }

    public function resetPassword()
    {
        $data = $this->request->getJSON(true) ?? [];
        $result = (new PasswordResetService())->resetPassword(
            (string) ($data['email'] ?? ''),
            (string) ($data['reset_token'] ?? ''),
            (string) ($data['password'] ?? ''),
            (string) ($data['password_confirmation'] ?? '')
        );

        return $this->respond($result, $result['success'] ? 200 : 400);
    }

    private function getBearerToken(): string
    {
        $header = $this->request->getHeaderLine('Authorization');

        if (preg_match('/Bearer\s+(.+)/i', $header, $matches)) {
            return trim($matches[1]);
        }

        return '';
    }
}

