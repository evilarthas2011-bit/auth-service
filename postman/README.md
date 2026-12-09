# Postman collections

## Auth Service (JAC-10)

Import `auth-service.postman_collection.json` into Postman.

### Required environment variables

| Variable | Example | Secret |
|----------|---------|--------|
| authUrl | http://localhost:8082 | no |
| userUrl | http://localhost:8081 | no |
| accessToken | (auto-set by Login request) | yes |
| refreshToken | (auto-set by Login request) | yes |
| adminAccessToken | (auto-set by Login admin) | yes |
| userId | (auto-set by Register/Login) | no |
