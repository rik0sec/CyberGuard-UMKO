<?php

namespace App\Controllers\Api;

use App\Models\UserModel;
use App\Services\AuthService;
use CodeIgniter\RESTful\ResourceController;

class ProfileController extends ResourceController
{
    private function getAuthenticatedUser(): ?array
    {
        $header = $this->request->getHeaderLine('Authorization');

        if (!preg_match('/Bearer\s+(.+)/i', $header, $matches)) {
            return null;
        }

        return (new AuthService())->findUserByToken(trim($matches[1]));
    }

    private function profileData(array $user): array
    {
        return [
            'id'                => $user['id'],
            'nim'               => $user['nim'],
            'nama_lengkap'      => $user['nama_lengkap'],
            'email'             => $user['email'],
            'role'              => $user['role'],
            'status'            => $user['status'],
            'program_studi'     => $user['program_studi'],
            'semester'          => $user['semester'],
            'foto_profil'       => $user['foto_profil'],
            'email_verified_at' => $user['email_verified_at'],
            'created_at'        => $user['created_at'],
            'updated_at'        => $user['updated_at'],
        ];
    }

    public function getProfile()
    {
        $user = $this->getAuthenticatedUser();

        if (!$user) {
            return $this->failUnauthorized('Token tidak valid atau kedaluwarsa.');
        }

        return $this->respond([
            'success' => true,
            'message' => 'Profil berhasil diambil.',
            'user'    => $this->profileData($user),
        ]);
    }

    public function updateProfile()
    {
        $user = $this->getAuthenticatedUser();

        if (!$user) {
            return $this->failUnauthorized('Token tidak valid atau kedaluwarsa.');
        }

        $data = $this->request->getJSON(true);

        if (!is_array($data)) {
            return $this->failValidationErrors('Format JSON tidak valid.');
        }

        $allowedFields = [
            'nama_lengkap',
            'program_studi',
            'semester',
            'foto_profil',
        ];

        $unknownFields = array_diff(array_keys($data), $allowedFields);

        if (!empty($unknownFields)) {
            return $this->failValidationErrors(
                'Field tidak diizinkan: ' . implode(', ', $unknownFields)
            );
        }

        if (empty($data)) {
            return $this->failValidationErrors('Tidak ada data yang diperbarui.');
        }

        $updateData = [];

        if (array_key_exists('nama_lengkap', $data)) {
            if (!is_string($data['nama_lengkap'])) {
                return $this->failValidationErrors('Nama lengkap harus berupa teks.');
            }

            $nama = trim($data['nama_lengkap']);

            if ($nama === '' || mb_strlen($nama) > 100) {
                return $this->failValidationErrors(
                    'Nama lengkap wajib diisi dan maksimal 100 karakter.'
                );
            }

            $updateData['nama_lengkap'] = $nama;
        }

        if (array_key_exists('program_studi', $data)) {
            if ($data['program_studi'] !== null && !is_string($data['program_studi'])) {
                return $this->failValidationErrors('Program studi tidak valid.');
            }

            $prodi = trim((string) ($data['program_studi'] ?? ''));

            if (mb_strlen($prodi) > 100) {
                return $this->failValidationErrors(
                    'Program studi maksimal 100 karakter.'
                );
            }

            $updateData['program_studi'] = $prodi === '' ? null : $prodi;
        }

        if (array_key_exists('semester', $data)) {
            $semester = $data['semester'];

            if ($semester !== null) {
                if (
                    !is_int($semester) ||
                    $semester < 1 ||
                    $semester > 14
                ) {
                    return $this->failValidationErrors(
                        'Semester harus berupa angka antara 1 sampai 14.'
                    );
                }
            }

            $updateData['semester'] = $semester;
        }

        if (array_key_exists('foto_profil', $data)) {
            if ($data['foto_profil'] !== null && !is_string($data['foto_profil'])) {
                return $this->failValidationErrors('Format foto profil tidak valid.');
            }

            $foto = trim((string) ($data['foto_profil'] ?? ''));

            if (mb_strlen($foto) > 255) {
                return $this->failValidationErrors(
                    'Lokasi foto profil maksimal 255 karakter.'
                );
            }

            $updateData['foto_profil'] = $foto === '' ? null : $foto;
        }

        $updateData['updated_at'] = date('Y-m-d H:i:s');

        $userModel = new UserModel();

        if (!$userModel->update((int) $user['id'], $updateData)) {
            return $this->failServerError('Gagal memperbarui profil.');
        }

        $updatedUser = $userModel->find((int) $user['id']);

        return $this->respond([
            'success' => true,
            'message' => 'Profil berhasil diperbarui.',
            'user'    => $this->profileData($updatedUser),
        ]);
    }

    /**
     * Upload foto profil untuk akun yang sedang login.
     * File disimpan sebagai aset statis di public/uploads/profiles dan
     * path relatifnya disimpan ke kolom users.foto_profil yang sudah ada.
     */
    public function uploadPhoto()
    {
        $user = $this->getAuthenticatedUser();

        if (!$user) {
            return $this->failUnauthorized('Token tidak valid atau kedaluwarsa.');
        }

        $rules = [
            'foto_profil' => [
                'uploaded[foto_profil]',
                'max_size[foto_profil,2048]',
                'mime_in[foto_profil,image/jpeg,image/png,image/webp]',
                'ext_in[foto_profil,jpg,jpeg,png,webp]',
                'max_dims[foto_profil,2048,2048]',
            ],
        ];

        if (!$this->validateData([], $rules)) {
            return $this->failValidationErrors($this->validator->getErrors());
        }

        $file = $this->request->getFile('foto_profil');

        if (!$file || !$file->isValid() || $file->hasMoved()) {
            return $this->failValidationErrors('Foto profil tidak valid.');
        }

        $dir = FCPATH . 'uploads' . DIRECTORY_SEPARATOR . 'profiles' . DIRECTORY_SEPARATOR;
        $extension = strtolower($file->getExtension() ?: 'jpg');
        $newName = (int) $user['id'] . '_' . bin2hex(random_bytes(12)) . '.' . $extension;

        if (!$file->move($dir, $newName, true)) {
            return $this->failServerError('Gagal menyimpan foto profil.');
        }

        $relativePath = '/uploads/profiles/' . $newName;
        $userModel = new UserModel();

        if (!$userModel->update((int) $user['id'], [
            'foto_profil' => $relativePath,
            'updated_at'  => date('Y-m-d H:i:s'),
        ])) {
            return $this->failServerError('Gagal memperbarui foto profil.');
        }

        $updatedUser = $userModel->find((int) $user['id']);

        return $this->respond([
            'success' => true,
            'message' => 'Foto profil berhasil diunggah.',
            'user'    => $this->profileData($updatedUser),
        ]);
    }

    /**
     * Mengganti password akun yang sedang login.
     * Password lama diverifikasi dari hash di database dan password baru
     * disimpan dengan mekanisme hashing yang sama seperti register/reset.
     */
    public function changePassword()
    {
        $user = $this->getAuthenticatedUser();

        if (!$user) {
            return $this->failUnauthorized('Token tidak valid atau kedaluwarsa.');
        }

        $data = $this->request->getJSON(true);

        if (!is_array($data)) {
            return $this->failValidationErrors('Format JSON tidak valid.');
        }

        $rules = [
            'password_lama' => [
                'rules'  => 'required',
                'errors' => ['required' => 'Password lama wajib diisi.'],
            ],
            'password_baru' => [
                'rules'  => 'required|min_length[8]|max_length[255]',
                'errors' => [
                    'required'   => 'Password baru wajib diisi.',
                    'min_length' => 'Password baru minimal 8 karakter.',
                    'max_length' => 'Password baru maksimal 255 karakter.',
                ],
            ],
            'password_baru_confirmation' => [
                'rules'  => 'required|matches[password_baru]',
                'errors' => [
                    'required' => 'Konfirmasi password baru wajib diisi.',
                    'matches'  => 'Konfirmasi password baru tidak cocok.',
                ],
            ],
        ];

        if (!$this->validateData($data, $rules)) {
            return $this->failValidationErrors($this->validator->getErrors());
        }

        // findUserByToken() sengaja menyembunyikan password_hash, jadi ambil
        // baris lengkap hanya untuk verifikasi internal. Hash tidak dikirim balik.
        $userModel = new UserModel();
        $current = $userModel->find((int) $user['id']);

        if (
            !$current ||
            !password_verify((string) $data['password_lama'], $current['password_hash'])
        ) {
            return $this->failValidationErrors('Password lama tidak sesuai.');
        }

        $newPassword = (string) $data['password_baru'];

        if (password_verify($newPassword, $current['password_hash'])) {
            return $this->failValidationErrors(
                'Password baru tidak boleh sama dengan password lama.'
            );
        }

        $updated = $userModel->update((int) $user['id'], [
            'password_hash' => password_hash($newPassword, PASSWORD_DEFAULT),
            'updated_at'    => date('Y-m-d H:i:s'),
        ]);

        if (!$updated) {
            return $this->failServerError('Gagal memperbarui password.');
        }

        return $this->respond([
            'success' => true,
            'message' => 'Password berhasil diperbarui.',
        ]);
    }
}
