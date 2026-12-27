// Exécuter avec mongosh sur appointment_db après mongoimport et avant le premier lancement.
// Préserve les IDs Long; n'efface ni la base MySQL ni la collection Mongo.
db.appointments.updateMany(
  { statut: { $ne: "CANCELLED" }, reservedSlotId: { $exists: false } },
  [{ $set: { reservedSlotId: "$slotId", version: { $ifNull: ["$version", NumberLong(0)] } } }]
);
const max = db.appointments.aggregate([{ $group: { _id: null, maxId: { $max: "$id" } } }]).toArray();
db.sequence_counters.updateOne(
  { _id: "appointments" },
  { $max: { sequence: max.length ? NumberLong(max[0].maxId) : NumberLong(0) } },
  { upsert: true }
);
db.appointments.createIndex({ reservedSlotId: 1 }, { unique: true, sparse: true, name: "uq_appointment_reserved_slot" });
