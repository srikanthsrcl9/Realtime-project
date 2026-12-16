const state = {
  token: sessionStorage.getItem('shop-token'),
  user: JSON.parse(sessionStorage.getItem('shop-user') || 'null'),
  authMode: 'login',
  products: [],
  editingProductId: null,
  editingCategoryId: null,
  categories: []
};
const modal = () => bootstrap.Modal.getOrCreateInstance(document.getElementById('auth-modal'));
const esc = value => String(value ?? '').replace(/[&<>"']/g, char => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[char]));
function productImage(url, name, imageClass, placeholderClass) {
  if (!url) return `<div class="${placeholderClass}" aria-hidden="true">◇</div>`;
  return `<img class="${imageClass}" src="${esc(url)}" alt="${esc(name)}" onerror="showImagePlaceholder(this, '${placeholderClass}')">`;
}
function showImagePlaceholder(image, placeholderClass) {
  const placeholder = document.createElement('div');
  placeholder.className = placeholderClass;
  placeholder.setAttribute('aria-hidden', 'true');
  placeholder.textContent = '◇';
  image.replaceWith(placeholder);
}
async function api(url, options = {}) {
  const headers = {'Content-Type':'application/json', ...(options.headers || {})};
  if (state.token) headers.Authorization = `Bearer ${state.token}`;
  const response = await fetch(url, {...options, headers});
  if (response.status === 204) return null;
  const payload = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(payload.error || payload.message || Object.values(payload.details || {}).join(', ') || 'Request failed');
  return payload;
}
function notify(message) {
  const toast = document.getElementById('toast');
  toast.textContent = message;
  toast.classList.add('show');
  setTimeout(() => toast.classList.remove('show'), 2600);
}
function syncNav() {
  const loggedIn = Boolean(state.token && state.user);
  document.getElementById('auth-button').textContent = loggedIn ? 'Sign out' : 'Sign in';
  document.getElementById('auth-button').onclick = loggedIn ? logout : openAuth;
  document.getElementById('orders-link').classList.toggle('d-none', !loggedIn || state.user.role !== 'CUSTOMER');
  document.getElementById('admin-link').classList.toggle('d-none', !loggedIn || state.user.role !== 'ADMIN');
}
function logout() {
  state.token = null; state.user = null;
  sessionStorage.removeItem('shop-token'); sessionStorage.removeItem('shop-user');
  syncNav(); showStore(); notify('Signed out');
}
function openAuth() { setAuthMode('login'); modal().show(); }
function setAuthMode(mode) {
  state.authMode = mode;
  document.getElementById('auth-title').textContent = mode === 'login' ? 'Sign in' : 'Create account';
  document.getElementById('auth-submit').textContent = mode === 'login' ? 'Sign in' : 'Create account';
  document.getElementById('name-field').classList.toggle('d-none', mode === 'login');
  document.getElementById('auth-name').required = mode === 'register';
}
document.getElementById('auth-form').addEventListener('submit', async event => {
  event.preventDefault();
  const body = {email: document.getElementById('auth-email').value, password: document.getElementById('auth-password').value};
  if (state.authMode === 'register') body.name = document.getElementById('auth-name').value;
  try {
    const result = await api(`/api/auth/${state.authMode === 'login' ? 'login' : 'register'}`, {method:'POST', body:JSON.stringify(body)});
    state.token = result.token;
    state.user = {id:result.id, name:result.name, email:result.email, role:result.role};
    sessionStorage.setItem('shop-token', state.token); sessionStorage.setItem('shop-user', JSON.stringify(state.user));
    modal().hide(); syncNav(); notify(`Welcome, ${result.name}`);
  } catch (error) { notify(error.message); }
});
async function loadCategories() {
  state.categories = await api('/api/categories');
  const select = document.getElementById('category-filter');
  select.innerHTML = '<option value="">All categories</option>' + state.categories.map(c => `<option value="${c.id}">${esc(c.name)}</option>`).join('');
}
async function loadProducts() {
  const params = new URLSearchParams();
  const search = document.getElementById('search').value.trim();
  const categoryId = document.getElementById('category-filter').value;
  if (search) params.set('q', search);
  if (categoryId) params.set('categoryId', categoryId);
  try {
    const products = await api(`/api/products?${params}`);
    const list = document.getElementById('products');
    list.innerHTML = products.length ? products.map(p => `
      <div class="col-6 col-lg-3"><article class="card product-card">
        ${productImage(p.imageUrl, p.name, 'card-img-top product-image', 'product-placeholder')}
        <div class="card-body d-flex flex-column"><small class="text-secondary">${esc(p.categoryName)}</small>
          <h3 class="h6 mt-1">${esc(p.name)}</h3><p class="small text-secondary flex-grow-1">${esc(p.description || '')}</p>
          <div class="d-flex justify-content-between align-items-center"><strong>$${Number(p.price).toFixed(2)}</strong>
          <button class="btn btn-sm btn-warning" onclick="addToCart(${p.id})" ${p.stock < 1 ? 'disabled' : ''}>${p.stock < 1 ? 'Sold out' : 'Add to cart'}</button></div>
          <small class="text-secondary mt-2">${p.stock} in stock</small>
        </div></article></div>`).join('') : '<p class="text-secondary">No products found. Try another search.</p>';
  } catch (error) { notify(error.message); }
}
async function addToCart(id) {
  if (!state.token) { openAuth(); return; }
  try { const cart = await api(`/api/cart/items/${id}`, {method:'POST'}); updateCartCount(cart); notify('Added to your cart'); }
  catch (error) { notify(error.message); }
}
function updateCartCount(cart) {
  document.getElementById('cart-count').textContent = cart.items.reduce((sum, item) => sum + item.quantity, 0);
}
function showStore() {
  document.getElementById('store-view').classList.remove('d-none');
  document.getElementById('panel').classList.add('d-none');
  loadProducts();
}
function showPanel(title, html) {
  document.getElementById('store-view').classList.add('d-none');
  const panel = document.getElementById('panel');
  panel.classList.remove('d-none');
  panel.innerHTML = `<div class="d-flex justify-content-between align-items-center mb-4"><h2 class="h3">${title}</h2><button class="btn btn-outline-dark btn-sm" onclick="showStore()">Continue shopping</button></div>${html}`;
}
async function showCart() {
  if (!state.token) { openAuth(); return; }
  try {
    const cart = await api('/api/cart'); updateCartCount(cart);
    const rows = cart.items.map(item => `<tr><td><div class="d-flex align-items-center gap-2">${productImage(item.imageUrl, item.name, 'cart-product-image', 'product-thumbnail-placeholder')}<span>${esc(item.name)}</span></div></td><td>$${Number(item.unitPrice).toFixed(2)}</td>
      <td><input aria-label="Quantity" class="form-control form-control-sm quantity-input" type="number" min="1" value="${item.quantity}" onchange="changeQuantity(${item.productId}, this.value)"></td>
      <td>$${Number(item.subtotal).toFixed(2)}</td><td><button class="btn btn-sm btn-outline-danger" onclick="removeItem(${item.productId})">Remove</button></td></tr>`).join('');
    showPanel('Your cart', `<div class="table-responsive bg-white rounded p-3"><table class="table align-middle"><thead><tr><th>Product</th><th>Price</th><th>Qty</th><th>Subtotal</th><th></th></tr></thead><tbody>${rows || '<tr><td colspan="5" class="text-center text-secondary py-4">Your cart is empty</td></tr>'}</tbody></table>
      <div class="d-flex justify-content-end align-items-center gap-3"><strong>Total: $${Number(cart.total).toFixed(2)}</strong><button class="btn btn-warning" onclick="checkout()" ${cart.items.length ? '' : 'disabled'}>Place order</button></div></div>`);
  } catch (error) { notify(error.message); }
}
async function changeQuantity(id, quantity) {
  try { await api(`/api/cart/items/${id}`, {method:'PUT', body:JSON.stringify({quantity:Number(quantity)})}); showCart(); }
  catch (error) { notify(error.message); showCart(); }
}
async function removeItem(id) {
  try { await api(`/api/cart/items/${id}`, {method:'DELETE'}); showCart(); }
  catch (error) { notify(error.message); }
}
async function checkout() {
  try { const order = await api('/api/orders', {method:'POST'}); notify(`Order #${order.id} placed`); showOrders(); }
  catch (error) { notify(error.message); }
}
async function showOrders() {
  try {
    const orders = await api('/api/orders/my');
    const html = orders.length ? orders.map(o => `<article class="admin-section"><div class="d-flex justify-content-between"><strong>Order #${o.id}</strong><span class="badge text-bg-secondary">${esc(o.status)}</span></div>
      <small class="text-secondary">${new Date(o.createdAt).toLocaleString()}</small><ul class="mt-3 list-unstyled">${o.items.map(i => `<li class="d-flex align-items-center gap-2 mb-2">${productImage(i.imageUrl, i.name, 'order-product-image', 'product-thumbnail-placeholder')}<span>${esc(i.name)} × ${i.quantity} — $${Number(i.subtotal).toFixed(2)}</span></li>`).join('')}</ul><strong>Total: $${Number(o.total).toFixed(2)}</strong></article>`).join('') : '<p>You have not placed any orders yet.</p>';
    showPanel('Order history', html);
  } catch (error) { notify(error.message); }
}
async function showAdmin() {
  try {
    const [products, categories, orders, users] = await Promise.all([
      api('/api/products'), api('/api/categories'), api('/api/orders'), api('/api/admin/users')
    ]);
    state.products = products;
    state.categories = categories;
    const categoryOptions = categories.map(c => `<option value="${c.id}">${esc(c.name)}</option>`).join('');
    const productRows = products.map(p => `<tr><td>${esc(p.name)}</td><td>$${Number(p.price).toFixed(2)}</td><td>${p.stock}</td><td>${esc(p.categoryName)}</td><td><button class="btn btn-sm btn-outline-dark me-1" onclick="editProduct(${p.id})">Edit</button><button class="btn btn-sm btn-outline-danger" onclick="deleteProduct(${p.id})">Delete</button></td></tr>`).join('');
    const orderRows = orders.map(o => `<tr><td>#${o.id}</td><td>${esc(o.customerEmail)}</td><td>$${Number(o.total).toFixed(2)}</td><td><select class="form-select form-select-sm" onchange="setOrderStatus(${o.id}, this.value)">${['PLACED','PROCESSING','SHIPPED','DELIVERED','CANCELLED'].map(s => `<option ${o.status === s ? 'selected' : ''}>${s}</option>`).join('')}</select></td></tr>`).join('');
    const userRows = users.map(u => `<tr><td>${esc(u.name)}</td><td>${esc(u.email)}</td><td>${esc(u.role)}</td></tr>`).join('');
    showPanel('Admin dashboard', `
      <section class="admin-section"><h3 class="h5">Add product</h3><form id="product-form" class="row g-2">
        <div class="col-md-4"><input class="form-control" name="name" placeholder="Product name" required></div>
        <div class="col-md-2"><input class="form-control" name="price" type="number" min="0.01" step="0.01" placeholder="Price" required></div>
        <div class="col-md-2"><input class="form-control" name="stock" type="number" min="0" placeholder="Stock" required></div>
        <div class="col-md-4"><select class="form-select" name="categoryId" required>${categoryOptions}</select></div>
        <div class="col-md-6"><input class="form-control" name="imageUrl" placeholder="Image URL (optional)"></div>
        <div class="col-md-6"><input class="form-control" name="description" placeholder="Description"></div>
        <div class="col-12"><button id="product-submit" class="btn btn-warning">Create product</button><button id="product-cancel" type="button" class="btn btn-outline-secondary ms-2 d-none" onclick="cancelProductEdit()">Cancel</button></div></form></section>
      <section class="admin-section"><h3 class="h5">Products</h3><div class="table-responsive"><table class="table"><thead><tr><th>Name</th><th>Price</th><th>Stock</th><th>Category</th><th></th></tr></thead><tbody>${productRows}</tbody></table></div></section>
      <section class="admin-section"><h3 class="h5">Add category</h3><form id="category-form" class="row g-2"><div class="col-md-4"><input class="form-control" name="name" placeholder="Category name" required></div><div class="col-md-6"><input class="form-control" name="description" placeholder="Description"></div><div class="col-md-2"><button class="btn btn-warning">Add</button></div></form>
      <ul class="mt-3">${categories.map(c => `<li>${esc(c.name)} — ${esc(c.description || '')} <button class="btn btn-sm btn-outline-dark ms-2" onclick="editCategory(${c.id})">Edit</button><button class="btn btn-sm btn-outline-danger ms-1" onclick="deleteCategory(${c.id})">Delete</button></li>`).join('')}</ul></section>
      <section class="admin-section"><h3 class="h5">Orders</h3><div class="table-responsive"><table class="table"><thead><tr><th>Order</th><th>Customer</th><th>Total</th><th>Status</th></tr></thead><tbody>${orderRows}</tbody></table></div></section>
      <section class="admin-section"><h3 class="h5">Users</h3><div class="table-responsive"><table class="table"><thead><tr><th>Name</th><th>Email</th><th>Role</th></tr></thead><tbody>${userRows}</tbody></table></div></section>`);
    document.getElementById('product-form').addEventListener('submit', createProduct);
    document.getElementById('category-form').addEventListener('submit', createCategory);
  } catch (error) { notify(error.message); }
}
async function createProduct(event) {
  event.preventDefault();
  const form = Object.fromEntries(new FormData(event.currentTarget).entries());
  form.price = Number(form.price); form.stock = Number(form.stock); form.categoryId = Number(form.categoryId);
  try {
    const editingId = state.editingProductId;
    await api(editingId ? `/api/products/${editingId}` : '/api/products', {method:editingId ? 'PUT' : 'POST', body:JSON.stringify(form)});
    state.editingProductId = null; notify(editingId ? 'Product updated' : 'Product created'); showAdmin();
  }
  catch (error) { notify(error.message); }
}
async function createCategory(event) {
  event.preventDefault(); const data = Object.fromEntries(new FormData(event.currentTarget).entries());
  try {
    const editingId = state.editingCategoryId;
    await api(editingId ? `/api/categories/${editingId}` : '/api/categories', {method:editingId ? 'PUT' : 'POST', body:JSON.stringify(data)});
    state.editingCategoryId = null; notify(editingId ? 'Category updated' : 'Category created'); showAdmin();
  }
  catch (error) { notify(error.message); }
}
function editProduct(id) {
  const product = state.products.find(item => item.id === id);
  if (!product) return;
  const form = document.getElementById('product-form');
  state.editingProductId = id;
  form.elements.name.value = product.name;
  form.elements.price.value = product.price;
  form.elements.stock.value = product.stock;
  form.elements.categoryId.value = product.categoryId;
  form.elements.imageUrl.value = product.imageUrl || '';
  form.elements.description.value = product.description || '';
  document.getElementById('product-submit').textContent = 'Save product';
  document.getElementById('product-cancel').classList.remove('d-none');
  form.scrollIntoView({behavior:'smooth'});
}
function cancelProductEdit() {
  state.editingProductId = null;
  const form = document.getElementById('product-form');
  form.reset();
  document.getElementById('product-submit').textContent = 'Create product';
  document.getElementById('product-cancel').classList.add('d-none');
}
function editCategory(id) {
  const category = state.categories.find(item => item.id === id);
  if (!category) return;
  const form = document.getElementById('category-form');
  state.editingCategoryId = id;
  form.elements.name.value = category.name;
  form.elements.description.value = category.description || '';
  form.querySelector('button').textContent = 'Save';
  form.scrollIntoView({behavior:'smooth'});
}
async function deleteProduct(id) {
  if (!confirm('Delete this product?')) return;
  try {
    await api(`/api/products/${id}`, {method:'DELETE'});
    if (state.editingProductId === id) state.editingProductId = null;
    notify('Product deleted'); showAdmin();
  }
  catch (error) { notify(error.message); }
}
async function deleteCategory(id) {
  if (!confirm('Delete this category? It cannot be removed while it has products.')) return;
  try {
    await api(`/api/categories/${id}`, {method:'DELETE'});
    if (state.editingCategoryId === id) state.editingCategoryId = null;
    notify('Category deleted'); showAdmin();
  }
  catch (error) { notify(error.message); }
}
async function setOrderStatus(id, status) {
  try { await api(`/api/orders/${id}/status`, {method:'PATCH', body:JSON.stringify({status})}); notify('Order status updated'); }
  catch (error) { notify(error.message); }
}
document.getElementById('search').addEventListener('input', loadProducts);
document.getElementById('category-filter').addEventListener('change', loadProducts);
syncNav();
Promise.all([loadCategories()]).then(loadProducts).catch(error => notify(error.message));
