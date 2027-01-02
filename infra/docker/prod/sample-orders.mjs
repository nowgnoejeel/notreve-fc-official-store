// 예시 고객의 주문을 상태별로 하나씩 만든다. 고객과 관리자가 쓰는 API만 호출해 재고, 결제, 메일을 실제 흐름대로 남긴다.
// 이 컨테이너가 실패로 끝나면 화면이 시작되지 않으므로, 만들지 못해도 이유만 남기고 정상 종료한다.

const { API_URL, PAYMENT_GATEWAY_URL } = process.env;
const PASSWORD = "password1!";
const GATEWAY_WAIT_MS = 30_000;
const REQUEST_TIMEOUT_MS = 30_000;

const ADDRESS = {
  recipient: "Sample Fan",
  phone: "0151 000 0000",
  countryCode: "GB",
  address1: "1 Example Street",
  city: "Liverpool",
  postalCode: "L1 1AA",
};

/** 최신순 목록의 맨 위에 처리할 주문이 오도록 많이 진행된 주문부터 만든다. */
const ORDERS = [
  {
    items: [{
      product: "2026-27 Goalkeeper Shirt",
      size: "XL",
      player: "PICKFORD",
      badge: "RL Player And No Room For Racism",
    }],
    steps: [prepare, startMarking, ship("SAMPLE0001GB"), deliver],
  },
  {
    items: [{ product: "Crest Hoodie", size: "M" }, { product: "Crest Beanie" }],
    steps: [prepare, ship("SAMPLE0002GB")],
  },
  { items: [{ product: "Crest Backpack" }], steps: [cancelByCustomer] },
  {
    items: [{ product: "2026-27 Third Replica Shirt", size: "L", badge: "Reimerp League Player" }],
    steps: [prepare, startMarking],
  },
  { items: [{ product: "2026-27 Home Replica Shirt", size: "M", player: "GREALISH" }], steps: [prepare] },
  { items: [{ product: "Classic Scarf", quantity: 2 }], steps: [] },
];

/** 쿠키를 기억하고 CSRF 토큰을 보내는 로그인 사용자 */
class Session {
  #cookies = new Map();

  static async login(email) {
    const session = new Session();
    // 첫 GET의 응답으로 CSRF 토큰을 받는다.
    await session.get("/api/products?pageSize=1");
    await session.send("POST", "/api/auth/login", { email, password: PASSWORD });
    return session;
  }

  get(path) {
    return this.send("GET", path);
  }

  async send(method, path, body, headers = {}) {
    const response = await request(`${method} ${path}`, API_URL + path, {
      method,
      headers: {
        ...headers,
        ...(body && { "Content-Type": "application/json" }),
        Cookie: [...this.#cookies].map(([name, value]) => `${name}=${value}`).join("; "),
        "X-XSRF-TOKEN": this.#cookies.get("XSRF-TOKEN") ?? "",
      },
      body: body && JSON.stringify(body),
    });
    for (const cookie of response.headers.getSetCookie()) {
      const [, name, value] = cookie.match(/^([^=]+)=([^;]*)/);
      this.#cookies.set(name, value);
    }
    const text = await response.text();
    if (!response.ok) {
      throw new Error(`${method} ${path} 요청이 ${response.status}로 거절됐습니다. ${text}`);
    }
    return text ? JSON.parse(text) : null;
  }
}

async function request(label, url, options) {
  try {
    return await fetch(url, { ...options, signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS) });
  } catch (error) {
    throw new Error(`${label} 요청을 보내지 못했습니다. ${error.cause?.message ?? error.message}`);
  }
}

function prepare({ admin, orderNumber }) {
  return admin.send("POST", `/api/admin/orders/${orderNumber}/prepare`);
}

function startMarking({ admin, orderNumber }) {
  return admin.send("POST", `/api/admin/orders/${orderNumber}/start-marking`);
}

function ship(trackingNumber) {
  return ({ admin, orderNumber }) =>
    admin.send("POST", `/api/admin/orders/${orderNumber}/ship`, { carrier: "Royal Mail", trackingNumber });
}

function deliver({ admin, orderNumber }) {
  return admin.send("POST", `/api/admin/orders/${orderNumber}/deliver`);
}

function cancelByCustomer({ customer, orderNumber }) {
  return customer.send("POST", `/api/orders/${orderNumber}/cancel`);
}

/** 상태 코드와 관계없이 응답이 오면 연결된 것으로 본다. */
async function waitForPaymentGateway() {
  const deadline = Date.now() + GATEWAY_WAIT_MS;
  while (Date.now() < deadline) {
    try {
      await fetch(PAYMENT_GATEWAY_URL, { signal: AbortSignal.timeout(3_000) });
      return;
    } catch {
      await new Promise((resolve) => setTimeout(resolve, 1_000));
    }
  }
  throw new Error("결제 서버에 연결하지 못했습니다. 결제 서버를 켠 뒤 다시 실행하면 예시 주문을 만듭니다.");
}

function find(list, matches, label) {
  const found = list.find(matches);
  if (!found) {
    throw new Error(`${label}을(를) 찾지 못했습니다.`);
  }
  return found;
}

async function addToCart(customer, { product: name, size = "ONE_SIZE", player, badge, quantity = 1 }) {
  const { items } = await customer.get(`/api/products?pageSize=60&q=${encodeURIComponent(name)}`);
  const { id } = find(items, (item) => item.name === name, `상품 ${name}`);
  const product = await customer.get(`/api/products/${id}`);
  await customer.send("POST", "/api/cart/items", {
    variantId: find(product.variants, (variant) => variant.size === size, `${name}의 사이즈 ${size}`).id,
    quantity,
    marking: player && {
      playerId: find(product.marking?.players ?? [], (option) => option.name === player, `선수 ${player}`).id,
    },
    badgeId: badge && find(product.badges, (option) => option.name === badge, `배지 ${badge}`).id,
  });
}

/** 앞서 만들다 멈췄거나 결제가 확정되지 않아 남은 상품이 다음 주문에 섞이지 않게 한다. */
async function emptyCart(customer) {
  const { items } = await customer.get("/api/cart");
  for (const item of items) {
    await customer.send("DELETE", `/api/cart/items/${item.id}`);
  }
}

/** @returns 정해진 상태까지 진행했는지 */
async function createOrder(customer, admin, addressId, { items, steps }) {
  await emptyCart(customer);
  for (const item of items) {
    await addToCart(customer, item);
  }
  const checkout = await customer.get(`/api/checkout?addressId=${addressId}`);
  const { orderNumber } = await customer.send(
    "POST",
    "/api/orders",
    { addressId, expectedTotal: checkout.totalAmount, customisationAgreed: checkout.customised },
    { "Idempotency-Key": crypto.randomUUID() },
  );
  const paid = await customer.send("POST", `/api/orders/${orderNumber}/payment`, { cardToken: "tok_approve" });
  if (paid.status !== "PAID") {
    console.warn(`주문 ${orderNumber}: 결제한 뒤 상태가 ${paid.status}라서 더 진행하지 않습니다.`);
    return false;
  }
  for (const step of steps) {
    await step({ customer, admin, orderNumber });
  }
  const { status, totalAmount } = await customer.get(`/api/orders/${orderNumber}`);
  console.log(`주문 ${orderNumber}: ${status}, £${(totalAmount / 100).toFixed(2)}`);
  return true;
}

async function main() {
  const customer = await Session.login("fan@notrevefc.local");
  const { totalCount } = await customer.get("/api/orders?pageSize=1");
  if (totalCount > 0) {
    console.log("예시 고객의 주문이 이미 있어 건너뜁니다.");
    return;
  }
  await waitForPaymentGateway();
  const admin = await Session.login("admin@notrevefc.local");
  const addresses = await customer.get("/api/members/me/addresses");
  const address = addresses.find((saved) => saved.isDefault) ?? addresses[0]
    ?? await customer.send("POST", "/api/members/me/addresses", ADDRESS);
  let completed = 0;
  for (const [index, order] of ORDERS.entries()) {
    try {
      completed += await createOrder(customer, admin, address.id, order) ? 1 : 0;
    } catch (error) {
      throw new Error(`${index + 1}번째 주문(${order.items[0].product}): ${error.message}`);
    }
  }
  if (completed < ORDERS.length) {
    throw new Error(`${ORDERS.length}건 중 ${completed}건만 정해진 상태까지 진행했습니다.`);
  }
  console.log("예시 주문을 모두 만들었습니다.");
}

try {
  await main();
} catch (error) {
  console.error(`예시 주문을 모두 만들지 못했습니다. ${error.message}`);
  console.error("일부만 만들어졌으면 다시 실행해도 채우지 않습니다. infra/docker/prod에서 docker compose down -v로 초기화한 뒤 다시 실행하세요.");
}
