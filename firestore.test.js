const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_customer_1";
const BOB_UID = "bob_provider_2";
const CHARLIE_UID = "charlie_outsider_3";
const ADMIN_UID = "admin_root_9";
const ADMIN_EMAIL = "p9189757@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastDate = (offsetMs = 2000) => new Date(Date.now() - offsetMs);
const futureDate = () => new Date(Date.now() + 60000);

function validUserPayload(uid, overrides = {}) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    displayName: "Alice Sharma",
    email: "alice@example.com",
    phone: "+91 9876543210",
    city: "Bengaluru",
    address: "12 MG Road, Indiranagar",
    role: "customer",
    accountStatus: "active",
    favoriteProviderIds: [],
    darkMode: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validCategoryPayload(overrides = {}) {
  const ts = pastDate(5000);
  return {
    name: "Electricians",
    slug: "electricians",
    description: "Wiring, switches, MCB & inverter repair",
    iconKey: "bolt",
    basePrice: 299,
    sortOrder: 1,
    active: true,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validProviderPayload(ownerUid, overrides = {}) {
  const ts = pastDate(5000);
  return {
    ownerUid,
    businessName: "SparkFix Electricals",
    ownerName: "Bob Verma",
    categoryId: "cat_electricians",
    categoryName: "Electricians",
    bio: "Certified electrician with 8 years of residential experience.",
    city: "Bengaluru",
    serviceArea: "Indiranagar & Koramangala",
    latitude: 12.9716,
    longitude: 77.5946,
    baseRate: 349,
    experienceYears: 8,
    workingHours: "08:00 AM - 08:00 PM",
    available: true,
    approvalStatus: "pending",
    ratingAvg: 0,
    reviewCount: 0,
    completedJobs: 0,
    photoKey: "img_provider_electrician",
    verificationDocName: "id_license.jpg",
    verificationSubmitted: true,
    services: [
      { name: "Fan Installation", price: 349, durationMins: 45, description: "Ceiling or exhaust fan" },
    ],
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validBookingPayload(customerUid, providerId, providerOwnerUid, overrides = {}) {
  const ts = pastDate(5000);
  return {
    customerUid,
    customerName: "Alice Sharma",
    customerPhone: "+91 9876543210",
    serviceAddress: "12 MG Road, Indiranagar, Bengaluru",
    providerId,
    providerOwnerUid,
    providerName: "SparkFix Electricals",
    categoryName: "Electricians",
    serviceName: "Fan Installation",
    scheduledDate: "2026-12-12",
    scheduledTime: "10:00 AM",
    notes: "Please bring ladder",
    status: "pending",
    serviceAmount: 500,
    commissionRate: 12.0,
    platformCommission: 60,
    providerPayout: 440,
    paymentMethod: "cod",
    paymentStatus: "unpaid",
    paymentReference: "",
    reviewed: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("1. Unauthenticated requests are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("categories").where("active", "==", true).get());
  await assertFails(unauthDb.collection("providers").where("approvalStatus", "==", "approved").get());
  await assertFails(unauthDb.collection("bookings").where("customerUid", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("complaints").where("userUid", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("platform_settings").doc("config").get());
});

test("2. User profile PII isolation, shadow-field guard, and anti-privilege-escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Valid customer registration succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );

  // Cannot self-assign admin role on create
  await assertFails(
    charlieDb.collection("users").doc(CHARLIE_UID).set(
      validUserPayload(CHARLIE_UID, { role: "admin" })
    )
  );

  // Cannot inject extra @DocumentId 'id' or shadow field 'isVerified'
  await assertFails(
    charlieDb.collection("users").doc(CHARLIE_UID).set(
      validUserPayload(CHARLIE_UID, { id: CHARLIE_UID })
    )
  );
  await assertFails(
    charlieDb.collection("users").doc(CHARLIE_UID).set(
      validUserPayload(CHARLIE_UID, { isVerified: true })
    )
  );

  // Future timestamp rejected
  await assertFails(
    charlieDb.collection("users").doc(CHARLIE_UID).set(
      validUserPayload(CHARLIE_UID, { createdAt: futureDate(), updatedAt: futureDate() })
    )
  );

  // Alice updates her profile & favorites
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      city: "Mumbai",
      favoriteProviderIds: ["prov_1"],
      darkMode: true,
      updatedAt: pastDate(1000),
    })
  );

  // Alice cannot elevate to admin or mutate createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Charlie cannot read Alice's PII or list /users
  await assertFails(charlieDb.collection("users").doc(ALICE_UID).get());
  await assertFails(charlieDb.collection("users").get());
});

test("3. Bootstrapped Admin email spoofing test (unverified rejected, verified allowed)", async () => {
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const realAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  await assertFails(
    spoofedAdminDb.collection("categories").doc("cat_elec").set(validCategoryPayload())
  );
  await assertSucceeds(
    realAdminDb.collection("categories").doc("cat_elec").set(validCategoryPayload())
  );
  await assertSucceeds(realAdminDb.collection("users").get());
});

test("4. Categories & Providers: filtered customer queries succeed, unfiltered fail, self-approval denied", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    adminDb.collection("categories").doc("cat_electricians").set(validCategoryPayload())
  );

  // Customer cannot create categories
  await assertFails(
    aliceDb.collection("categories").doc("cat_hack").set(validCategoryPayload())
  );

  // Filtered category query succeeds; unfiltered rejected for non-admin
  await assertSucceeds(aliceDb.collection("categories").where("active", "==", true).get());
  await assertFails(aliceDb.collection("categories").get());

  // Bob registers as pending provider (succeeds), cannot self-approve (fails)
  await assertFails(
    bobDb.collection("providers").doc("prov_spoof").set(
      validProviderPayload(BOB_UID, { approvalStatus: "approved" })
    )
  );
  await assertSucceeds(
    bobDb.collection("providers").doc("prov_bob").set(validProviderPayload(BOB_UID))
  );

  // Bob edits own services & availability, cannot self-approve
  await assertSucceeds(
    bobDb.collection("providers").doc("prov_bob").update({
      available: false,
      workingHours: "09:00 AM - 07:00 PM",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection("providers").doc("prov_bob").update({
      approvalStatus: "approved",
      updatedAt: pastDate(1000),
    })
  );

  // Admin approves provider
  await assertSucceeds(
    adminDb.collection("providers").doc("prov_bob").update({
      approvalStatus: "approved",
      updatedAt: pastDate(500),
    })
  );

  // Customer filtered provider list succeeds; unfiltered fails
  await assertSucceeds(
    aliceDb.collection("providers").where("approvalStatus", "==", "approved").get()
  );
  await assertFails(aliceDb.collection("providers").get());

  // Provider own query succeeds
  await assertSucceeds(
    bobDb.collection("providers").where("ownerUid", "==", BOB_UID).get()
  );
});

test("5. Bookings state machine, terminal state lock, payments, and chat messages", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(
    adminDb.collection("providers").doc("prov_bob").set(
      validProviderPayload(BOB_UID, { approvalStatus: "approved" })
    )
  );

  // Customer creates booking
  await assertSucceeds(
    aliceDb.collection("bookings").doc("book_1").set(
      validBookingPayload(ALICE_UID, "prov_bob", BOB_UID)
    )
  );

  // Customer cannot directly mark booking accepted or completed
  await assertFails(
    aliceDb.collection("bookings").doc("book_1").update({
      status: "completed",
      updatedAt: pastDate(1000),
    })
  );

  // Customer pays via UPI
  await assertSucceeds(
    aliceDb.collection("bookings").doc("book_1").update({
      paymentMethod: "upi",
      paymentStatus: "paid",
      paymentReference: "UPI-REF-99182",
      updatedAt: pastDate(1000),
    })
  );

  // Provider accepts -> in_progress -> completed
  await assertSucceeds(
    bobDb.collection("bookings").doc("book_1").update({
      status: "accepted",
      updatedAt: pastDate(900),
    })
  );
  await assertSucceeds(
    bobDb.collection("bookings").doc("book_1").update({
      status: "in_progress",
      updatedAt: pastDate(800),
    })
  );
  await assertSucceeds(
    bobDb.collection("bookings").doc("book_1").update({
      status: "completed",
      updatedAt: pastDate(700),
    })
  );

  // Terminal state lock: Provider cannot revert completed booking
  await assertFails(
    bobDb.collection("bookings").doc("book_1").update({
      status: "cancelled",
      updatedAt: pastDate(600),
    })
  );

  // Charlie cannot read or list Alice/Bob's booking
  await assertFails(charlieDb.collection("bookings").doc("book_1").get());
  await assertFails(charlieDb.collection("bookings").get());

  // Filtered queries match Kotlin repository
  await assertSucceeds(
    aliceDb.collection("bookings").where("customerUid", "==", ALICE_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("bookings").where("providerOwnerUid", "==", BOB_UID).get()
  );

  // Chat messages scoped to booking participants
  const msgTs = pastDate(500);
  await assertSucceeds(
    aliceDb.collection("bookings").doc("book_1").collection("messages").doc("m1").set({
      senderUid: ALICE_UID,
      senderName: "Alice Sharma",
      senderRole: "customer",
      customerUid: ALICE_UID,
      providerOwnerUid: BOB_UID,
      text: "Are you on the way?",
      createdAt: msgTs,
    })
  );
  await assertSucceeds(
    bobDb.collection("bookings").doc("book_1").collection("messages")
      .where("providerOwnerUid", "==", BOB_UID).get()
  );
  // Outsider Charlie cannot read or send chat message
  await assertFails(
    charlieDb.collection("bookings").doc("book_1").collection("messages").doc("m1").get()
  );
  await assertFails(
    charlieDb.collection("bookings").doc("book_1").collection("messages").doc("m2").set({
      senderUid: CHARLIE_UID,
      senderName: "Charlie",
      senderRole: "customer",
      customerUid: ALICE_UID,
      providerOwnerUid: BOB_UID,
      text: "Intruder",
      createdAt: msgTs,
    })
  );

  // Customer submits verified review for completed booking
  await assertSucceeds(
    aliceDb.collection("reviews").doc("rev_1").set({
      bookingId: "book_1",
      providerId: "prov_bob",
      providerName: "SparkFix Electricals",
      customerUid: ALICE_UID,
      customerName: "Alice Sharma",
      rating: 5,
      comment: "Punctual and clean wiring job!",
      visible: true,
      createdAt: pastDate(400),
    })
  );
  await assertSucceeds(
    aliceDb.collection("bookings").doc("book_1").update({
      reviewed: true,
      updatedAt: pastDate(300),
    })
  );
  await assertSucceeds(
    bobDb.collection("reviews").where("visible", "==", true).get()
  );
});

test("6. Notifications, Complaints, and Platform Settings", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Notifications subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n1").set({
      senderUid: ALICE_UID,
      title: "Booking Confirmed",
      body: "SparkFix accepted your appointment",
      type: "booking",
      relatedId: "book_1",
      read: false,
      createdAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n1").update({
      read: true,
    })
  );
  await assertFails(
    charlieDb.collection("users").doc(ALICE_UID).collection("notifications").get()
  );

  // Complaints
  const ts = pastDate(2000);
  await assertSucceeds(
    aliceDb.collection("complaints").doc("comp_1").set({
      userUid: ALICE_UID,
      userName: "Alice Sharma",
      bookingId: "book_1",
      subject: "Late arrival",
      description: "Technician arrived 25 minutes after slot.",
      category: "service_quality",
      status: "open",
      adminResponse: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("complaints").where("userUid", "==", ALICE_UID).get()
  );
  await assertFails(charlieDb.collection("complaints").doc("comp_1").get());
  await assertFails(
    aliceDb.collection("complaints").doc("comp_1").update({
      adminResponse: "Fake admin note",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("complaints").doc("comp_1").update({
      status: "resolved",
      adminResponse: "Issued 10% goodwill voucher.",
      updatedAt: pastDate(500),
    })
  );

  // Platform settings
  await assertFails(
    aliceDb.collection("platform_settings").doc("config").set({
      commissionPercent: 1.0,
      supportPhone: "+91 1800-000-000",
      supportEmail: "support@localpro.app",
      upiMerchantId: "localpro@upi",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("platform_settings").doc("config").set({
      commissionPercent: 12.0,
      supportPhone: "+91 1800-120-5500",
      supportEmail: "support@localpro.app",
      upiMerchantId: "localpro@icici",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(aliceDb.collection("platform_settings").doc("config").get());
});
