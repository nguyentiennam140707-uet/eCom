import sqlite3
conn = sqlite3.connect(r'd:\GitHub\eCom\ecom.db')
cursor = conn.cursor()
cursor.execute("SELECT sql FROM sqlite_master WHERE type='table' AND name='users'")
print('Schema:', cursor.fetchone())
cursor.execute("SELECT id, name, email, role, status FROM users ORDER BY id")
rows = cursor.fetchall()
print(f'Total users: {len(rows)}')
for row in rows:
    print(row)
# Check UNIQUE constraints
cursor.execute("PRAGMA index_list('users')")
indexes = cursor.fetchall()
print('Indexes:', indexes)
for idx in indexes:
    cursor.execute(f"PRAGMA index_info('{idx[1]}')")
    print(f'  {idx[1]}:', cursor.fetchall())
conn.close()