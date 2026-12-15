-- NHA GHE: xoa hold (huy don / thanh toan that bai / het han).  ARGV[1] = holdId
for _, key in ipairs(KEYS) do redis.call('HDEL', key, 'h:' .. ARGV[1]) end
return 0
