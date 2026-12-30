const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CLIENT_UID = "client_ana_01";
const PRO_UID = "pro_bela_01";
const OTHER_UID = "other_user_99";
const ADMIN_UID = "admin_01";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastDate = (ms = 5000) => new Date(Date.now() - ms);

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write core collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(CLIENT_UID).get());
  await assertFails(unauth.collection("posts").where("visibility", "==", "public").get());
  await assertFails(unauth.collection("bookings").where("participantUids", "array-contains", CLIENT_UID).get());
});

test("Users PII isolation: owner can read/write own profile, others denied, cannot self-suspend", async () => {
  const ana = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const other = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    ana.collection("users").doc(CLIENT_UID).set({
      userId: CLIENT_UID,
      fullName: "Ana Silva",
      email: "ana@example.com",
      role: "client",
      status: "active",
      notificationsEnabled: true,
      acceptedTerms: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Other user denied PII read
  await assertFails(other.collection("users").doc(CLIENT_UID).get());
  await assertFails(other.collection("users").doc(CLIENT_UID).update({ fullName: "Hijacked", updatedAt: pastDate(1000) }));

  // Owner cannot tamper status or createdAt
  await assertFails(ana.collection("users").doc(CLIENT_UID).update({ status: "suspended", updatedAt: pastDate(1000) }));
  await assertSucceeds(ana.collection("users").doc(CLIENT_UID).update({ fullName: "Ana M. Silva", updatedAt: pastDate(1000) }));
});

test("Professional profile, service, and post creation + query alignment", async () => {
  const pro = testEnv.authenticatedContext(PRO_UID).firestore();
  const ana = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const now = pastDate();

  // Cannot self-assign premiumActive: true
  await assertFails(
    pro.collection("professionalProfiles").doc(PRO_UID).set({
      ownerId: PRO_UID,
      fullName: "Bela Santos",
      businessName: "Bela Unha Studio",
      categories: ["MANICURE"],
      province: "Luanda",
      serviceMode: "salon",
      approvalStatus: "approved",
      premiumActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    pro.collection("professionalProfiles").doc(PRO_UID).set({
      ownerId: PRO_UID,
      fullName: "Bela Santos",
      businessName: "Bela Unha Studio",
      categories: ["MANICURE", "PEDICURE"],
      province: "Luanda",
      municipality: "Belas",
      serviceMode: "both",
      approvalStatus: "approved",
      premiumActive: false,
      featuredActive: false,
      followerCount: 0,
      postCount: 0,
      ratingAvg: 0,
      ratingCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Aligned list query succeeds, unfiltered fails
  await assertSucceeds(ana.collection("professionalProfiles").where("approvalStatus", "==", "approved").get());
  await assertFails(ana.collection("professionalProfiles").get());

  // Create service & post
  await assertSucceeds(
    pro.collection("services").doc("srv_gel").set({
      ownerId: PRO_UID,
      category: "MANICURE",
      name: "Unhas de gel",
      priceKz: 5000,
      durationMinutes: 60,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    pro.collection("posts").doc("post_1").set({
      authorId: PRO_UID,
      businessName: "Bela Unha Studio",
      category: "MANICURE",
      caption: "Unhas de gel com acabamento natural.",
      imageUrls: ["drawable:img_work_manicure"],
      serviceId: "srv_gel",
      serviceName: "Unhas de gel",
      priceKz: 5000,
      visibility: "public",
      likeCount: 0,
      commentCount: 0,
      viewCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(ana.collection("posts").where("visibility", "==", "public").get());
  await assertFails(ana.collection("posts").doc("post_1").delete());
});

test("Booking lifecycle, participant isolation, and verified completed review", async () => {
  const ana = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const pro = testEnv.authenticatedContext(PRO_UID).firestore();
  const other = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    ana.collection("bookings").doc("bk_1").set({
      clientId: CLIENT_UID,
      clientName: "Ana Silva",
      proId: PRO_UID,
      proBusinessName: "Bela Unha Studio",
      participantUids: [CLIENT_UID, PRO_UID],
      serviceId: "srv_gel",
      serviceName: "Unhas de gel",
      category: "MANICURE",
      priceKz: 5000,
      durationMinutes: 60,
      dateKey: "2026-12-30",
      timeSlot: "10:00",
      locationType: "salon",
      paymentMethod: "Direto ao profissional",
      status: "pending",
      statusHistory: ["pending"],
      reviewed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Third party cannot view or modify booking
  await assertFails(other.collection("bookings").doc("bk_1").get());
  await assertSucceeds(ana.collection("bookings").where("participantUids", "array-contains", CLIENT_UID).get());

  // Review blocked while booking is still pending
  await assertFails(
    ana.collection("reviews").doc("bk_1").set({
      bookingId: "bk_1",
      clientId: CLIENT_UID,
      clientName: "Ana Silva",
      proId: PRO_UID,
      rating: 5,
      comment: "Excelente!",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Pro confirms and completes booking
  await assertSucceeds(
    pro.collection("bookings").doc("bk_1").update({
      status: "confirmed",
      statusHistory: ["pending", "confirmed"],
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    pro.collection("bookings").doc("bk_1").update({
      status: "completed",
      statusHistory: ["pending", "confirmed", "completed"],
      updatedAt: pastDate(1000),
    })
  );

  // Review now succeeds after completion
  await assertSucceeds(
    ana.collection("reviews").doc("bk_1").set({
      bookingId: "bk_1",
      clientId: CLIENT_UID,
      clientName: "Ana Silva",
      proId: PRO_UID,
      rating: 5,
      comment: "Trabalho impecável!",
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

test("Subscriptions and manual payments require admin approval", async () => {
  const pro = testEnv.authenticatedContext(PRO_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID, {
    email: "kaizerwanhenga@gmail.com",
    email_verified: true,
  }).firestore();
  const spoofAdmin = testEnv.authenticatedContext(OTHER_UID, {
    email: "kaizerwanhenga@gmail.com",
    email_verified: false,
  }).firestore();
  const now = pastDate();

  // Pro cannot self-activate premium
  await assertFails(
    pro.collection("subscriptions").doc(PRO_UID).set({
      proId: PRO_UID,
      plan: "premium_monthly",
      status: "active",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Pro submits pending manual payment
  await assertSucceeds(
    pro.collection("payments").doc("pay_1").set({
      proId: PRO_UID,
      proBusinessName: "Bela Unha Studio",
      planType: "premium_monthly",
      amountKz: 1500,
      referenceCode: "REF-2026-001",
      proofNote: "Transferência efectuada via Express",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Pro and spoofed unverified email admin CANNOT approve payment
  await assertFails(pro.collection("payments").doc("pay_1").update({ status: "approved", updatedAt: pastDate(1000) }));
  await assertFails(spoofAdmin.collection("payments").doc("pay_1").update({ status: "approved", updatedAt: pastDate(1000) }));

  // Verified admin CAN approve payment
  await assertSucceeds(
    admin.collection("payments").doc("pay_1").update({
      status: "approved",
      adminNote: "Comprovativo confirmado.",
      updatedAt: pastDate(500),
    })
  );
});

test("User-scoped likes, savedPosts, following, and future timestamp rejection", async () => {
  const ana = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const other = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    ana.collection("users").doc(CLIENT_UID).collection("savedPosts").doc("post_1").set({
      targetId: "post_1",
      createdAt: now,
    })
  );
  await assertSucceeds(ana.collection("users").doc(CLIENT_UID).collection("savedPosts").get());
  await assertFails(other.collection("users").doc(CLIENT_UID).collection("savedPosts").get());

  // Tampered future timestamp rejected
  await assertFails(
    ana.collection("users").doc(CLIENT_UID).collection("likes").doc("post_1").set({
      targetId: "post_1",
      createdAt: new Date(Date.now() + 60000),
    })
  );
});

test("Signed-in user can read own non-existent professionalProfile but not another user's", async () => {
  const ana = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const other = testEnv.authenticatedContext(OTHER_UID).firestore();

  // Owner listening to their not-yet-created professional profile succeeds (doc does not exist yet)
  const ownSnap = await assertSucceeds(ana.collection("professionalProfiles").doc(CLIENT_UID).get());
  if (ownSnap.exists) {
    throw new Error("Expected own professional profile not to exist yet");
  }

  // Another user probing a non-existent or non-approved profile is denied
  await assertFails(other.collection("professionalProfiles").doc(CLIENT_UID).get());
});

test("Only registered professionals can publish posts with completed work images", async () => {
  const ana = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const pro = testEnv.authenticatedContext(PRO_UID).firestore();
  const now = pastDate();

  // Client without professionalProfile cannot create a post
  await assertFails(
    ana.collection("posts").doc("client_post_denied").set({
      authorId: CLIENT_UID,
      businessName: "Cliente",
      category: "MANICURE",
      caption: "Tentativa de publicação sem perfil profissional",
      imageUrls: ["data:image/jpeg;base64,/9j/4AAQSkZJRg=="],
      visibility: "public",
      likeCount: 0,
      commentCount: 0,
      viewCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Registered professional CAN create a post with a compressed work photo
  await assertSucceeds(
    pro.collection("professionalProfiles").doc(PRO_UID).set({
      ownerId: PRO_UID,
      fullName: "Bela Santos",
      businessName: "Bela Domicílio",
      categories: ["MANICURE"],
      province: "Luanda",
      serviceMode: "home",
      approvalStatus: "approved",
      premiumActive: false,
      featuredActive: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    pro.collection("posts").doc("pro_post_ok").set({
      authorId: PRO_UID,
      businessName: "Bela Domicílio",
      category: "MANICURE",
      caption: "Trabalho concluído ao domicílio.",
      imageUrls: ["data:image/jpeg;base64,/9j/4AAQSkZJRg=="],
      visibility: "public",
      likeCount: 0,
      commentCount: 0,
      viewCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});


