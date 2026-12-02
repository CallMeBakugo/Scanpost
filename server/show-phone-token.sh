#!/bin/sh
# Run privately on the Docker host when pairing the phone.
exec docker exec paperless python manage.py shell -v 0 -c 'from rest_framework.authtoken.models import Token; print(Token.objects.get(user__username="scanpost-mobile").key)'
