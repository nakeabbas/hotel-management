// Generates the Postman collection and environments from one place, so the
// collection stays readable in git and can be regenerated after an API change.
// Run: node postman/build-collection.cjs
const fs = require('fs');
const path = require('path');

const BASE = '{{baseUrl}}';
const jsonHeader = [{ key: 'Content-Type', value: 'application/json' }];
const accept = [{ key: 'Accept', value: 'application/json' }];

function req(name, method, urlPath, opts = {}) {
  const header = opts.body ? jsonHeader.concat(opts.header || []) : accept.concat(opts.header || []);
  const item = {
    name,
    request: {
      method,
      header,
      url: {
        raw: BASE + urlPath,
        host: ['{{baseUrl}}'],
        path: urlPath.replace(/^\//, '').split('/'),
        ...(opts.query ? { query: opts.query } : {}),
      },
      ...(opts.desc ? { description: opts.desc } : {}),
      ...(opts.body
        ? {
            body: {
              mode: 'raw',
              raw: JSON.stringify(opts.body, null, 2),
              options: { raw: { language: 'json' } },
            },
          }
        : {}),
      ...(opts.script
        ? { event: [{ listen: 'test', script: { type: 'text/javascript', exec: opts.script } }] }
        : {}),
    },
  };
  return item;
}

const saveToken = [
  'const body = pm.response.json();',
  'const token = body.token || body.accessToken || body.access_token;',
  'if (token) { pm.environment.set("token", token); console.log("token saved"); }',
  'else { console.log("no token in the response: " + JSON.stringify(body)); }',
];

const saveId = (variable) => [
  'const body = pm.response.json();',
  `if (body.id) { pm.environment.set("${variable}", body.id); }`,
];

const page = (extra = []) => [
  { key: 'page', value: '0', description: 'zero-based page index' },
  { key: 'size', value: '20' },
  { key: 'sort', value: 'id,desc' },
].concat(extra);

const collection = {
  info: {
    name: 'Hotel Management API',
    description: [
      'Spring Boot hotel management REST API (Java 17, MySQL, JWT).',
      '',
      '**How to use:** run *Auth → Login* first. Its test script stores the bearer token in the',
      '`token` environment variable, and the collection uses `{{token}}` for every other request.',
      'Create a room and a guest next: those requests save `{{roomId}}` and `{{guestId}}`,',
      'which the reservation, billing and housekeeping requests then use.',
      '',
      '**Environments:** `Hotel Management - EC2` points at the running instance',
      '(http://16.179.119.111:8080); `Hotel Management - Local` at http://localhost:8080.',
      '',
      'The `Login` request uses the dev seed account admin@hotel.local / Admin@12345.',
      'On the EC2 instance the `prod` profile is active, where that seed is disabled,',
      'so there the first admin has to be created before any request will authenticate.',
    ].join('\n'),
    schema: 'https://schema.getpostman.com/json/collection/v2.1.0/collection.json',
  },
  auth: { type: 'bearer', bearer: [{ key: 'token', value: '{{token}}', type: 'string' }] },
  variable: [
    { key: 'baseUrl', value: 'http://localhost:8080' },
    { key: 'token', value: '' },
  ],
  item: [
    {
      name: 'Auth',
      item: [
        req('Login', 'POST', '/api/v1/auth/login', {
          desc: 'Exchange staff credentials for a bearer token. Saves it into {{token}}.',
          body: { email: 'admin@hotel.local', password: 'Admin@12345' },
          script: saveToken,
        }),
        req('Login - wrong password (expect 401)', 'POST', '/api/v1/auth/login', {
          desc: 'Demonstrates the RFC 7807 problem+json error body.',
          body: { email: 'admin@hotel.local', password: 'wrong-password' },
        }),
      ],
    },
    {
      name: 'Rooms',
      item: [
        req('List rooms (paged, filtered)', 'GET', '/api/v1/rooms', {
          query: page([
            { key: 'type', value: 'DOUBLE', description: 'SINGLE|DOUBLE|TWIN|SUITE|FAMILY', disabled: true },
            { key: 'status', value: 'AVAILABLE', description: 'AVAILABLE|OCCUPIED|OUT_OF_SERVICE', disabled: true },
            { key: 'floor', value: '1', disabled: true },
          ]),
        }),
        req('Create room', 'POST', '/api/v1/rooms', {
          desc: 'ADMIN or MANAGER. Saves the new id into {{roomId}}.',
          body: { number: '101', floor: 1, type: 'DOUBLE', nightlyRate: 120.0, notes: 'Garden view' },
          script: saveId('roomId'),
        }),
        req('Get room', 'GET', '/api/v1/rooms/{{roomId}}'),
        req('Update room', 'PUT', '/api/v1/rooms/{{roomId}}', {
          desc: 'ADMIN or MANAGER.',
          body: { number: '101', floor: 1, type: 'SUITE', nightlyRate: 180.0, notes: 'Upgraded' },
        }),
        req('Change room status', 'PATCH', '/api/v1/rooms/{{roomId}}/status', {
          desc: 'AVAILABLE | OCCUPIED | OUT_OF_SERVICE',
          body: { status: 'OUT_OF_SERVICE' },
        }),
        req('Delete room (soft)', 'DELETE', '/api/v1/rooms/{{roomId}}', { desc: 'ADMIN only.' }),
      ],
    },
    {
      name: 'Guests',
      item: [
        req('List / search guests', 'GET', '/api/v1/guests', {
          query: page([{ key: 'q', value: 'ayesha', description: 'name or email fragment', disabled: true }]),
        }),
        req('Register guest', 'POST', '/api/v1/guests', {
          desc: 'Saves the new id into {{guestId}}.',
          body: {
            firstName: 'Ayesha',
            lastName: 'Khan',
            email: 'ayesha.khan@example.com',
            phone: '+92 300 1234567',
            nationality: 'PK',
            idDocument: 'CNIC-42101-1234567-1',
          },
          script: saveId('guestId'),
        }),
        req('Get guest', 'GET', '/api/v1/guests/{{guestId}}'),
        req('Update guest', 'PUT', '/api/v1/guests/{{guestId}}', {
          body: {
            firstName: 'Ayesha',
            lastName: 'Khan',
            email: 'ayesha.khan@example.com',
            phone: '+92 301 7654321',
            nationality: 'PK',
            idDocument: 'CNIC-42101-1234567-1',
          },
        }),
        req('Delete guest (soft)', 'DELETE', '/api/v1/guests/{{guestId}}', { desc: 'ADMIN only.' }),
      ],
    },
    {
      name: 'Reservations',
      item: [
        req('Check availability', 'GET', '/api/v1/reservations/availability', {
          desc: 'Rooms free for the range, cheapest first. The range is half-open: checkIn inclusive, checkOut exclusive.',
          query: [
            { key: 'checkIn', value: '2027-01-10' },
            { key: 'checkOut', value: '2027-01-13' },
            { key: 'type', value: 'DOUBLE', disabled: true },
            { key: 'guests', value: '2', disabled: true },
          ],
        }),
        req('Book a room', 'POST', '/api/v1/reservations', {
          desc: 'Returns 409 room-double-booked when the range overlaps an active reservation. Saves id into {{reservationId}}.',
          body: {
            roomId: '{{roomId}}',
            guestId: '{{guestId}}',
            checkIn: '2027-01-10',
            checkOut: '2027-01-13',
            guestCount: 2,
            notes: 'Late arrival',
          },
          script: saveId('reservationId'),
        }),
        req('Book the same room again (expect 409)', 'POST', '/api/v1/reservations', {
          desc: 'Demonstrates the double-booking guard.',
          body: {
            roomId: '{{roomId}}',
            guestId: '{{guestId}}',
            checkIn: '2027-01-11',
            checkOut: '2027-01-12',
            guestCount: 1,
          },
        }),
        req('List reservations', 'GET', '/api/v1/reservations', {
          query: [{ key: 'guestId', value: '{{guestId}}' }].concat(
            page().filter((q) => q.key !== 'sort')
          ),
        }),
        req('Get reservation', 'GET', '/api/v1/reservations/{{reservationId}}'),
        req('Confirm reservation', 'POST', '/api/v1/reservations/{{reservationId}}/confirm'),
        req('Check in', 'POST', '/api/v1/reservations/{{reservationId}}/check-in'),
        req('Check out', 'POST', '/api/v1/reservations/{{reservationId}}/check-out'),
        req('Cancel', 'POST', '/api/v1/reservations/{{reservationId}}/cancel'),
      ],
    },
    {
      name: 'Billing',
      item: [
        req('Create invoice for a reservation', 'POST', '/api/v1/invoices', {
          desc: 'Saves the new id into {{invoiceId}}.',
          body: {
            reservationId: '{{reservationId}}',
            lines: [
              { description: 'Room 101 x 3 nights', quantity: 3, unitPrice: 120.0 },
              { description: 'Breakfast', quantity: 6, unitPrice: 8.5 },
            ],
          },
          script: saveId('invoiceId'),
        }),
        req('List invoices', 'GET', '/api/v1/invoices', {
          query: [
            { key: 'status', value: 'OPEN', description: 'OPEN|PAID|VOID', disabled: true },
            { key: 'page', value: '0' },
            { key: 'size', value: '20' },
          ],
        }),
        req('Get invoice', 'GET', '/api/v1/invoices/{{invoiceId}}'),
        req('Invoice by reservation', 'GET', '/api/v1/invoices/by-reservation/{{reservationId}}'),
        req('Record payment', 'POST', '/api/v1/invoices/{{invoiceId}}/payments', {
          desc: 'method: CASH | CARD | BANK_TRANSFER | ONLINE',
          body: { amount: 100.0, method: 'CARD', reference: 'TXN-998877' },
        }),
        req('Void invoice', 'POST', '/api/v1/invoices/{{invoiceId}}/void', {
          body: { reason: 'Duplicate invoice' },
        }),
      ],
    },
    {
      name: 'Housekeeping',
      item: [
        req('Create task', 'POST', '/api/v1/housekeeping/tasks', {
          desc: 'Saves the new id into {{taskId}}.',
          body: {
            roomId: '{{roomId}}',
            scheduledFor: '2027-01-10',
            assignedTo: 'Maria',
            notes: 'Deep clean',
          },
          script: saveId('taskId'),
        }),
        req('List tasks', 'GET', '/api/v1/housekeeping/tasks', {
          query: [
            { key: 'date', value: '2027-01-10', disabled: true },
            { key: 'status', value: 'PENDING', disabled: true },
            { key: 'page', value: '0' },
            { key: 'size', value: '20' },
          ],
        }),
        req('Open tasks', 'GET', '/api/v1/housekeeping/tasks/open', {
          query: [
            { key: 'page', value: '0' },
            { key: 'size', value: '20' },
          ],
        }),
        req('Assign task', 'PATCH', '/api/v1/housekeeping/tasks/{{taskId}}/assign', {
          body: { assignedTo: 'Maria' },
        }),
        req('Start task', 'PATCH', '/api/v1/housekeeping/tasks/{{taskId}}/start'),
        req('Complete task', 'PATCH', '/api/v1/housekeeping/tasks/{{taskId}}/complete', {
          body: { notes: 'Done, room inspected' },
        }),
        req('Skip task', 'PATCH', '/api/v1/housekeeping/tasks/{{taskId}}/skip', {
          body: { notes: 'Guest extended stay' },
        }),
      ],
    },
    {
      name: 'Dashboard',
      item: [
        req('Occupancy', 'GET', '/api/v1/dashboard/occupancy'),
        req('Arrivals today', 'GET', '/api/v1/dashboard/arrivals-today'),
      ],
    },
    {
      name: 'Ops',
      item: [
        req('Health', 'GET', '/actuator/health', { desc: 'Liveness and readiness. No token needed.' }),
        req('OpenAPI document', 'GET', '/v3/api-docs'),
        req('Swagger UI', 'GET', '/swagger-ui/index.html'),
      ],
    },
  ],
};

const envValues = (baseUrl) => [
  { key: 'baseUrl', value: baseUrl, enabled: true },
  { key: 'token', value: '', enabled: true },
  { key: 'roomId', value: '', enabled: true },
  { key: 'guestId', value: '', enabled: true },
  { key: 'reservationId', value: '', enabled: true },
  { key: 'invoiceId', value: '', enabled: true },
  { key: 'taskId', value: '', enabled: true },
];

const outDir = __dirname;
fs.writeFileSync(
  path.join(outDir, 'Hotel-Management-API.postman_collection.json'),
  JSON.stringify(collection, null, 2) + '\n'
);

for (const [file, name, id, url] of [
  ['Hotel-Management-Local.postman_environment.json', 'Hotel Management - Local', 'hotel-management-local', 'http://localhost:8080'],
  ['Hotel-Management-EC2.postman_environment.json', 'Hotel Management - EC2', 'hotel-management-ec2', 'http://16.179.119.111:8080'],
]) {
  fs.writeFileSync(
    path.join(outDir, file),
    JSON.stringify({ id, name, values: envValues(url), _postman_variable_scope: 'environment' }, null, 2) + '\n'
  );
}

let count = 0;
for (const folder of collection.item) count += folder.item.length;
console.log(`collection: ${collection.item.length} folders, ${count} requests`);
