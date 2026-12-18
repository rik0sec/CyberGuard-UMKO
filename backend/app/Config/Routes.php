<?php

use CodeIgniter\Router\RouteCollection;

/**
 * @var RouteCollection $routes
 */

$routes->get('/', 'Home::index');

// ==========================================
// CYBERGUARD UMKO - AUTHENTICATION API
// ==========================================

$routes->group('api/v1/auth', static function ($routes) {

    // Registration & OTP
    $routes->post('register', 'Api\AuthController::register');
    $routes->post('verify-otp', 'Api\AuthController::verifyOtp');
    $routes->post('resend-otp', 'Api\AuthController::resendOtp');

    // Authentication
    $routes->post('login', 'Api\AuthController::login');
    $routes->get('me', 'Api\AuthController::me');
    $routes->post('logout', 'Api\AuthController::logout');

    $routes->post('forgot-password', 'Api\AuthController::forgotPassword');
    $routes->post('verify-reset-otp', 'Api\AuthController::verifyResetOtp');
    $routes->post('reset-password', 'Api\AuthController::resetPassword');
});

// ==========================================
// CYBERGUARD UMKO - PROFILE API
// ==========================================

$routes->group('api/v1/profile', static function ($routes) {
    $routes->get('/', 'Api\ProfileController::getProfile');
    $routes->put('/', 'Api\ProfileController::updateProfile');
    $routes->post('photo', 'Api\ProfileController::uploadPhoto');
    $routes->post('change-password', 'Api\ProfileController::changePassword');
});

// CYBERGUARD UMKO - DASHBOARD API
$routes->group('api/v1/dashboard', static function ($routes) {
    $routes->get('/', 'Api\DashboardController::index');
});

// ==========================================
// CYBERGUARD UMKO - LEARNING MODULE API
// ==========================================

$routes->group('api/v1/modules', static function ($routes) {
    $routes->get('/', 'Api\LearningModuleController::index');
    $routes->get('(:num)', 'Api\LearningModuleController::detail/$1');
    $routes->get('(:num)/progress', 'Api\LearningModuleController::getProgress/$1');
    $routes->put('(:num)/progress', 'Api\LearningModuleController::updateProgress/$1');
});

// ==========================================
// CYBERGUARD UMKO - QUIZ API
// ==========================================

$routes->group('api/v1', static function ($routes) {
    $routes->get('modules/(:num)/quiz', 'Api\QuizController::index/$1');
    $routes->post('modules/(:num)/quiz/submit', 'Api\QuizController::submit/$1');

    $routes->get('quiz/history', 'Api\QuizController::history');
    $routes->get('quiz/results/(:num)', 'Api\QuizController::result/$1');
});

// ==========================================
// CYBERGUARD UMKO - LAB API
// ==========================================

$routes->group('api/v1', static function ($routes) {
    $routes->get('labs', 'Api\LabController::index');
    $routes->get('labs/(:num)', 'Api\LabController::detail/$1');

    $routes->post('labs/(:num)/start', 'Api\LabController::start/$1');

    $routes->get('labs/attempts/(:num)', 'Api\LabController::attempt/$1');

    $routes->post(
        'labs/attempts/(:num)/steps/(:num)',
        'Api\LabController::submitStep/$1/$2'
    );

    $routes->post(
        'labs/attempts/(:num)/finish',
        'Api\LabController::finish/$1'
    );
});

// Incident Report API

$routes->get('api/v1/reports/categories', 'Api\IncidentReportController::categories');
$routes->get('api/v1/reports', 'Api\IncidentReportController::index');
$routes->post('api/v1/reports', 'Api\IncidentReportController::create');
$routes->get('api/v1/reports/(:num)', 'Api\IncidentReportController::detail/$1');
$routes->put('api/v1/reports/(:num)/status', 'Api\IncidentReportController::updateStatus/$1');

// ==========================================
// CYBERGUARD UMKO - LAB SANDBOX (SENGAJA RENTAN, DATA PALSU)
// ==========================================
$routes->group('api/v1/sandbox', static function ($routes) {
    $routes->get('labs', 'Api\LabSandboxController::labs');
    $routes->get('sqli/products', 'Api\LabSandboxController::sqliProducts');
    $routes->get('idor/orders', 'Api\LabSandboxController::idorOrders');
    $routes->get('idor/orders/(:num)', 'Api\LabSandboxController::idorOrder/$1');
    $routes->post('flag', 'Api\LabSandboxController::submitFlag');
    $routes->get('xss/search', 'Api\XssSandboxController::search');
});
