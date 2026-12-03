'use strict';

// Dev server proxy (ng serve): every /api call goes to the API Gateway, which routes it
// to the right microservice. The /api prefix is kept: the gateway expects it.
const target = process.env.GATEWAY_URL || 'http://localhost:8080';

module.exports = {
  '/api': {
    target,
    secure: false,
    changeOrigin: true,
  },
};
