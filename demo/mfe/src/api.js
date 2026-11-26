async function request(path, options = {}) {
  const response = await fetch(path, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(options.headers || {})
    }
  });
  if (response.status === 204) {
    return null;
  }
  const body = await response.json().catch(() => ({}));
  if (!response.ok) {
    const error = new Error(body.message || 'The request could not be completed.');
    error.status = response.status;
    throw error;
  }
  return body;
}

export function listProducts() {
  return request('/api/products');
}

export async function getDraft(productId, customerId) {
  const response = await fetch(`/api/products/${productId}/draft?customerId=${encodeURIComponent(customerId)}`);
  if (response.status === 404) {
    return null;
  }
  const body = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw new Error(body.message || 'The draft could not be read.');
  }
  return body;
}

export function openDraft(productId, customerId, startFresh) {
  return request(`/api/products/${productId}/drafts`, {
    method: 'POST',
    body: JSON.stringify({ customerId, startFresh })
  });
}

export function readStep(productId, customerId, stepKey) {
  return request(`/api/products/${productId}/draft/steps/${stepKey}?customerId=${encodeURIComponent(customerId)}`);
}

export function saveStep(productId, stepKey, customerId, answers) {
  return request(`/api/products/${productId}/draft/steps/${stepKey}`, {
    method: 'PUT',
    body: JSON.stringify({ customerId, answers })
  });
}

export function confirmStep(productId, stepKey, customerId, answers) {
  return request(`/api/products/${productId}/draft/steps/${stepKey}/confirm`, {
    method: 'POST',
    body: JSON.stringify({ customerId, answers })
  });
}

export function acknowledge(productId, customerId) {
  return request(`/api/products/${productId}/draft/ack`, {
    method: 'POST',
    body: JSON.stringify({ customerId })
  });
}
